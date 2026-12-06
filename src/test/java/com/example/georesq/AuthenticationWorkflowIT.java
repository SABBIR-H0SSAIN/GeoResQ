package com.example.georesq;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.http.MediaType.TEXT_HTML;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import com.example.georesq.user.UserAccountRepository;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@SpringBootTest(properties = {
        "ADMIN_EMAIL=" + AuthenticationWorkflowIT.ADMIN_EMAIL,
        "ADMIN_PASSWORD=" + AuthenticationWorkflowIT.PASSWORD
})
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class AuthenticationWorkflowIT {
    static final String ADMIN_EMAIL = "seeded-admin@example.test";
    static final String PASSWORD = "Test-GeoResQ-42!";
    private static final String AUTH = "/api/v1/auth";
    private static final String CURRENT_USER = "/api/v1/users/me";
    private static final String ADMIN_USERS = "/api/v1/admin/users";
    private static final String TEAMS = "/api/v1/teams";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JsonMapper json;

    @Autowired
    private UserAccountRepository accounts;

    @Autowired
    private PasswordEncoder passwords;

    @Test
    void browserSignInOpensEachRolesWorkPageAndHighlightsItsNavigation() throws Exception {
        String citizenEmail = "browser-workspace-citizen@example.test";
        String teamEmail = "browser-workspace-team@example.test";
        register(citizenEmail, "CITIZEN").andExpect(status().isCreated());
        register(teamEmail, "RESCUE_TEAM").andExpect(status().isCreated());

        MockHttpSession citizen = sessionOf(signInFromBrowser(citizenEmail, null)
                .andExpect(redirectedUrl("/requests")).andReturn());
        mvc.perform(get("/requests/new").session(citizen))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("aria-current=\"location\">My requests")))
                .andExpect(content().string(not(containsString("Dispatch queue"))));
        signInFromBrowser(teamEmail, null).andExpect(redirectedUrl("/teams/me"));
        signInFromBrowser(ADMIN_EMAIL, null).andExpect(redirectedUrl("/admin/dashboard"));
    }

    @Test
    void browserSignInReturnsToAnAuthorizedPageOpenedBeforeSignIn() throws Exception {
        String email = "browser-saved-request@example.test";
        register(email, "CITIZEN").andExpect(status().isCreated());
        MvcResult requestedPage = mvc.perform(get("/account/edit").accept(TEXT_HTML))
                .andExpect(redirectedUrl("/login"))
                .andReturn();

        signInFromBrowser(email, sessionOf(requestedPage))
                .andExpect(header().string("Location", startsWith("http://localhost/account/edit")));
    }

    @Test
    void citizenRegistrationReturns201AndStoresOnlyABcryptHash() throws Exception {
        register("Signup@Example.test", "CITIZEN")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("signup@example.test"))
                .andExpect(jsonPath("$.roles[0]").value("CITIZEN"))
                .andExpect(jsonPath("$.roles.length()").value(1))
                .andExpect(jsonPath("$.password").doesNotHaveJsonPath())
                .andExpect(jsonPath("$.passwordHash").doesNotHaveJsonPath());

        String hash = accounts.findByEmail("signup@example.test").orElseThrow().getPasswordHash();
        assertThat(hash).startsWith("$2").isNotEqualTo(PASSWORD);
        assertThat(passwords.matches(PASSWORD, hash)).isTrue();
    }

    @Test
    void publicRegistrationRequiresCsrfAndRejectsAdministratorRole() throws Exception {
        String email = "public-admin@example.test";
        mvc.perform(withJson(post(AUTH + "/register"), registration(email, "ADMIN")))
                .andExpect(status().isForbidden());
        register(email, "ADMIN").andExpect(status().isBadRequest());

        assertThat(accounts.findByEmail(email)).isEmpty();
    }

    @Test
    void duplicateEmailReturns409RegardlessOfCaseAndPreservesTheExistingRole() throws Exception {
        register("duplicate@example.test", "CITIZEN").andExpect(status().isCreated());
        register("Duplicate@Example.Test", "RESCUE_TEAM").andExpect(status().isConflict());

        MockHttpSession existing = signIn("Duplicate@Example.Test");
        mvc.perform(get(CURRENT_USER).session(existing))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.roles[0]").value("CITIZEN"))
                .andExpect(jsonPath("$.roles.length()").value(1));
    }

    @Test
    void loginRotatesTheSessionAndLogoutRequiresAFreshCsrfToken() throws Exception {
        String email = "session@example.test";
        mvc.perform(get(CURRENT_USER)).andExpect(status().isUnauthorized());
        register(email, "CITIZEN").andExpect(status().isCreated());
        mvc.perform(withJson(post(AUTH + "/login"), credentials(email, PASSWORD)))
                .andExpect(status().isForbidden());

        SessionToken beforeLogin = csrfToken(null);
        String originalId = beforeLogin.session().getId();
        login(email, "wrong-password", beforeLogin).andExpect(status().isUnauthorized());
        MockHttpSession signedIn = sessionOf(login(email, PASSWORD, beforeLogin).andExpect(status().isOk()).andReturn());
        assertThat(signedIn.getId()).isNotEqualTo(originalId);
        mvc.perform(get(CURRENT_USER).session(signedIn))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(email));

        mvc.perform(post(AUTH + "/logout").session(signedIn).header(beforeLogin.header(), beforeLogin.token()))
                .andExpect(status().isForbidden());
        SessionToken beforeLogout = csrfToken(signedIn);
        mvc.perform(beforeLogout.forRequest(post(AUTH + "/logout"))).andExpect(status().isNoContent());
        assertThat(signedIn.isInvalid()).isTrue();
        mvc.perform(get(CURRENT_USER)).andExpect(status().isUnauthorized());
    }

    @Test
    void adminAccountListingDistinguishesAnonymousCitizenAndAdministrator() throws Exception {
        mvc.perform(get(ADMIN_USERS)).andExpect(status().isUnauthorized());
        register("citizen-access@example.test", "CITIZEN").andExpect(status().isCreated());
        MockHttpSession citizen = signIn("citizen-access@example.test");
        mvc.perform(get(ADMIN_USERS).session(citizen)).andExpect(status().isForbidden());
        mvc.perform(get(TEAMS).session(citizen)).andExpect(status().isForbidden());

        MockHttpSession admin = signIn(ADMIN_EMAIL);
        mvc.perform(get(ADMIN_USERS).session(admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].email", hasItem(ADMIN_EMAIL)))
                .andExpect(jsonPath("$[*].passwordHash").doesNotHaveJsonPath());
    }

    @Test
    void teamOwnerCanSetAvailabilityOnlyAfterAdminApproval() throws Exception {
        SessionToken owner = teamSession("team-owner@example.test");
        SessionToken neighbor = teamSession("neighbor-team@example.test");
        SessionToken admin = csrfToken(signIn(ADMIN_EMAIL));
        String team = createTeam(owner);

        mvc.perform(get(team).session(neighbor.session())).andExpect(status().isForbidden());
        mvc.perform(withJson(neighbor.forRequest(put(team)), profile("neighbor@example.test")))
                .andExpect(status().isForbidden());
        mvc.perform(withJson(neighbor.forRequest(patch(team + "/availability")), available()))
                .andExpect(status().isForbidden());
        mvc.perform(withJson(owner.forRequest(patch(team + "/availability")), available()))
                .andExpect(status().isConflict());
        mvc.perform(withJson(owner.forRequest(patch(team + "/verification")), Map.of("verification", "VERIFIED")))
                .andExpect(status().isForbidden());

        mvc.perform(withJson(admin.forRequest(patch(team + "/verification")), Map.of("verification", "VERIFIED")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.verification").value("VERIFIED"))
                .andExpect(jsonPath("$.availability").value("UNAVAILABLE"));
        mvc.perform(withJson(owner.forRequest(patch(team + "/availability")), available()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.availability").value("AVAILABLE"));
        mvc.perform(owner.forRequest(delete(team))).andExpect(status().isConflict());
    }

    @Test
    void staleProfileEditsAndReviewDecisionsCannotOverwriteTheLatestVersion() throws Exception {
        SessionToken owner = teamSession("versioned-team@example.test");
        SessionToken admin = csrfToken(signIn(ADMIN_EMAIL));
        String team = createTeam(owner);
        long originalVersion = body(mvc.perform(get(team).session(owner.session()))
                .andExpect(status().isOk()).andReturn()).get("version").asLong();

        mvc.perform(withJson(owner.forRequest(put(team).param("version", Long.toString(originalVersion))),
                        profile("latest@example.test")))
                .andExpect(status().isOk());
        mvc.perform(withJson(owner.forRequest(put(team).param("version", Long.toString(originalVersion))),
                        profile("stale@example.test")))
                .andExpect(status().isConflict());
        mvc.perform(withJson(admin.forRequest(patch(team + "/verification")),
                        Map.of("verification", "VERIFIED", "version", originalVersion)))
                .andExpect(status().isConflict());
        mvc.perform(get(team).session(owner.session()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.contact").value("latest@example.test"))
                .andExpect(jsonPath("$.verification").value("PENDING"));
    }

    @Test
    void rejectedProfileCanBeCorrectedResubmittedAndWithdrawn() throws Exception {
        SessionToken owner = teamSession("resubmission-team@example.test");
        SessionToken admin = csrfToken(signIn(ADMIN_EMAIL));
        String team = createTeam(owner);

        mvc.perform(withJson(admin.forRequest(patch(team + "/verification")), Map.of("verification", "REJECTED")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.verification").value("REJECTED"));
        mvc.perform(withJson(owner.forRequest(put(team)), profile("corrected@example.test")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.verification").value("PENDING"))
                .andExpect(jsonPath("$.availability").value("UNAVAILABLE"));
        mvc.perform(owner.forRequest(delete(team))).andExpect(status().isNoContent());
        mvc.perform(get(TEAMS + "/me").session(owner.session())).andExpect(status().isNotFound());
    }

    private ResultActions register(String email, String role) throws Exception {
        return mvc.perform(withJson(csrfToken(null).forRequest(post(AUTH + "/register")), registration(email, role)));
    }

    private ResultActions login(String email, String password, SessionToken token) throws Exception {
        return mvc.perform(withJson(token.forRequest(post(AUTH + "/login")), credentials(email, password)));
    }

    private MockHttpSession signIn(String email) throws Exception {
        return sessionOf(login(email, PASSWORD, csrfToken(null)).andExpect(status().isOk()).andReturn());
    }

    private ResultActions signInFromBrowser(String email, MockHttpSession session) throws Exception {
        return mvc.perform(csrfToken(session).forRequest(post("/login"))
                .param("email", email)
                .param("password", PASSWORD));
    }

    private SessionToken teamSession(String email) throws Exception {
        register(email, "RESCUE_TEAM").andExpect(status().isCreated());
        return csrfToken(signIn(email));
    }

    private String createTeam(SessionToken owner) throws Exception {
        MvcResult created = mvc.perform(withJson(owner.forRequest(post(TEAMS)), profile("team@example.test")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.verification").value("PENDING"))
                .andExpect(jsonPath("$.availability").value("UNAVAILABLE"))
                .andReturn();
        return TEAMS + "/" + body(created).get("id").asLong();
    }

    private SessionToken csrfToken(MockHttpSession session) throws Exception {
        MockHttpServletRequestBuilder request = get(AUTH + "/csrf");
        if (session != null) {
            request.session(session);
        }
        MvcResult issued = mvc.perform(request).andExpect(status().isOk()).andReturn();
        JsonNode body = body(issued);
        return new SessionToken(sessionOf(issued), body.get("headerName").asText(), body.get("token").asText());
    }

    private static MockHttpSession sessionOf(MvcResult result) {
        return (MockHttpSession) result.getRequest().getSession(false);
    }

    private MockHttpServletRequestBuilder withJson(MockHttpServletRequestBuilder request, Map<String, ?> data) {
        return request.contentType(APPLICATION_JSON).content(json.writeValueAsBytes(data));
    }

    private JsonNode body(MvcResult result) {
        return json.readTree(result.getResponse().getContentAsByteArray());
    }

    private static Map<String, String> registration(String email, String role) {
        return Map.of("fullName", "Test volunteer", "email", email, "password", PASSWORD, "role", role);
    }

    private static Map<String, String> credentials(String email, String password) {
        return Map.of("email", email, "password", password);
    }

    private static Map<String, Object> profile(String contact) {
        return Map.of("name", "Flood Response Team", "contact", contact,
                "baseLatitude", new BigDecimal("22.845641"), "baseLongitude", new BigDecimal("89.540328"));
    }

    private static Map<String, String> available() {
        return Map.of("availability", "AVAILABLE");
    }

    private record SessionToken(MockHttpSession session, String header, String token) {
        MockHttpServletRequestBuilder forRequest(MockHttpServletRequestBuilder request) {
            return request.session(session).header(header, token).with(mockRequest -> {
                // Model a returned session cookie so Spring Security checks the requested session ID.
                mockRequest.setRequestedSessionId(session.getId());
                mockRequest.setRequestedSessionIdFromCookie(true);
                return mockRequest;
            });
        }
    }
}
