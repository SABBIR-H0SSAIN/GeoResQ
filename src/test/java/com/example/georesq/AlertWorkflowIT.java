package com.example.georesq;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import com.example.georesq.alert.IpLocationService;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@SpringBootTest(properties = {
        "ADMIN_EMAIL=" + AlertWorkflowIT.ADMIN_EMAIL,
        "ADMIN_PASSWORD=" + AlertWorkflowIT.PASSWORD
})
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class AlertWorkflowIT {
    static final String ADMIN_EMAIL = "alert-admin@example.test";
    static final String PASSWORD = "Test-GeoResQ-42!";
    private static final String AUTH = "/api/v1/auth";
    private static final String ALERTS = "/api/v1/alerts";
    private static final String PUBLIC_ALERTS = "/api/v1/public/alerts";
    private static final String ADMIN_DASHBOARD = "/api/v1/admin/dashboard/summary";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JsonMapper json;

    @MockitoBean
    private IpLocationService ipLocations;

    @BeforeEach
    void stubIpLocationUnavailable() {
        when(ipLocations.locate(any())).thenReturn(Optional.empty());
    }

    @Test
    void publicAlertsAndNearbyAreAccessibleAnonymouslyAndExcludeDraftOrResolvedAlerts() throws Exception {
        mvc.perform(get(PUBLIC_ALERTS)).andExpect(status().isOk());
        mvc.perform(get(PUBLIC_ALERTS + "/nearby"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.locationSource").value("UNAVAILABLE"))
                .andExpect(jsonPath("$.alerts.length()").value(0));
        mvc.perform(get(PUBLIC_ALERTS + "/nearby").param("lat", "23.8103"))
                .andExpect(status().isBadRequest());

        SessionToken admin = csrfToken(signIn(ADMIN_EMAIL));
        long alertId = createAlert(admin, alertPayload("Draft Monsoon Alert", "CIRCLE", 1000.0, 500.0));

        // Draft alert must not appear on public endpoints
        mvc.perform(get(PUBLIC_ALERTS))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].title", not(hasItem("Draft Monsoon Alert"))));
        mvc.perform(get(PUBLIC_ALERTS + "/" + alertId)).andExpect(status().isNotFound());

        // Publish -> visible publicly
        mvc.perform(admin.forRequest(patch(ALERTS + "/" + alertId + "/publish")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"));
        mvc.perform(get(PUBLIC_ALERTS))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].title", hasItem("Draft Monsoon Alert")));
        mvc.perform(get(PUBLIC_ALERTS + "/" + alertId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Draft Monsoon Alert"));

        // Resolve -> excluded from public endpoints
        mvc.perform(admin.forRequest(patch(ALERTS + "/" + alertId + "/resolve")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RESOLVED"));
        mvc.perform(get(PUBLIC_ALERTS))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].title", not(hasItem("Draft Monsoon Alert"))));
        mvc.perform(get(PUBLIC_ALERTS + "/" + alertId)).andExpect(status().isNotFound());
    }

    @Test
    void alertMutationsRequireAdminRoleAndRejectAnonymousCitizenAndRescueTeam() throws Exception {
        SessionToken admin = csrfToken(signIn(ADMIN_EMAIL));
        long alertId = createAlert(admin, alertPayload("Permission Check Alert", "CIRCLE", 1200.0, 400.0));

        // Anonymous requests -> 401
        mvc.perform(get(ALERTS)).andExpect(status().isUnauthorized());
        mvc.perform(withJson(csrfToken(null).forRequest(post(ALERTS)),
                        alertPayload("Anon Alert", "CIRCLE", 500.0, 100.0)))
                .andExpect(status().isUnauthorized());

        // Citizen -> 403 on all admin alert endpoints
        SessionToken citizen = userSession("alert-citizen@example.test", "CITIZEN");
        mvc.perform(get(ALERTS).session(citizen.session())).andExpect(status().isForbidden());
        mvc.perform(withJson(citizen.forRequest(post(ALERTS)),
                        alertPayload("Citizen Alert", "CIRCLE", 500.0, 100.0)))
                .andExpect(status().isForbidden());
        mvc.perform(withJson(citizen.forRequest(put(ALERTS + "/" + alertId)),
                        alertPayload("Citizen Update", "CIRCLE", 500.0, 100.0)))
                .andExpect(status().isForbidden());
        mvc.perform(citizen.forRequest(patch(ALERTS + "/" + alertId + "/publish")))
                .andExpect(status().isForbidden());
        mvc.perform(citizen.forRequest(patch(ALERTS + "/" + alertId + "/resolve")))
                .andExpect(status().isForbidden());
        mvc.perform(citizen.forRequest(delete(ALERTS + "/" + alertId)))
                .andExpect(status().isForbidden());

        // Rescue team -> 403 on alert creation
        SessionToken team = userSession("alert-team@example.test", "RESCUE_TEAM");
        mvc.perform(withJson(team.forRequest(post(ALERTS)),
                        alertPayload("Team Alert", "CIRCLE", 500.0, 100.0)))
                .andExpect(status().isForbidden());

        // Admin -> full CRUD lifecycle succeeds
        mvc.perform(withJson(admin.forRequest(put(ALERTS + "/" + alertId)),
                        alertPayload("Updated Permission Check Alert", "SQUARE", 1500.0, 300.0)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Updated Permission Check Alert"))
                .andExpect(jsonPath("$.zoneType").value("SQUARE"));
        mvc.perform(admin.forRequest(delete(ALERTS + "/" + alertId)))
                .andExpect(status().isNoContent());
    }

    @Test
    void nearbyEndpointClassifiesCircleAndSquareInsideNearbyAndOutsideBoundaries() throws Exception {
        SessionToken admin = csrfToken(signIn(ADMIN_EMAIL));

        long circleId = createAlert(admin, alertPayload("Circle Boundary Alert", "CIRCLE", 1000.0, 500.0));
        mvc.perform(admin.forRequest(patch(ALERTS + "/" + circleId + "/publish"))).andExpect(status().isOk());

        // Center (0m) -> INSIDE
        mvc.perform(get(PUBLIC_ALERTS + "/nearby")
                        .param("lat", "23.8103")
                        .param("lng", "90.4125"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.locationSource").value("COORDINATES"))
                .andExpect(jsonPath("$.alerts[?(@.alert.title=='Circle Boundary Alert')].proximityBand",
                        hasItem("INSIDE")));

        // ~1,200 m north -> NEARBY
        mvc.perform(get(PUBLIC_ALERTS + "/nearby")
                        .param("lat", "23.8211")
                        .param("lng", "90.4125"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.alerts[?(@.alert.title=='Circle Boundary Alert')].proximityBand",
                        hasItem("NEARBY")));

        // ~3,000 m north -> OUTSIDE (excluded)
        mvc.perform(get(PUBLIC_ALERTS + "/nearby")
                        .param("lat", "23.8373")
                        .param("lng", "90.4125"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.alerts[?(@.alert.title=='Circle Boundary Alert')]").isEmpty());

        // Clean up circle and verify SQUARE alert boundaries
        mvc.perform(admin.forRequest(patch(ALERTS + "/" + circleId + "/resolve"))).andExpect(status().isOk());

        long squareId = createAlert(admin, alertPayload("Square Boundary Alert", "SQUARE", 1000.0, 500.0));
        mvc.perform(admin.forRequest(patch(ALERTS + "/" + squareId + "/publish"))).andExpect(status().isOk());

        // ~800 m north and ~800 m east -> INSIDE square
        mvc.perform(get(PUBLIC_ALERTS + "/nearby")
                        .param("lat", "23.8175")
                        .param("lng", "90.4203"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.alerts[?(@.alert.title=='Square Boundary Alert')].proximityBand",
                        hasItem("INSIDE")));

        // ~1,250 m north -> NEARBY
        mvc.perform(get(PUBLIC_ALERTS + "/nearby")
                        .param("lat", "23.8215")
                        .param("lng", "90.4125"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.alerts[?(@.alert.title=='Square Boundary Alert')].proximityBand",
                        hasItem("NEARBY")));

        // ~2,500 m north -> OUTSIDE
        mvc.perform(get(PUBLIC_ALERTS + "/nearby")
                        .param("lat", "23.8328")
                        .param("lng", "90.4125"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.alerts[?(@.alert.title=='Square Boundary Alert')]").isEmpty());

        mvc.perform(admin.forRequest(patch(ALERTS + "/" + squareId + "/resolve"))).andExpect(status().isOk());
    }

    @Test
    void publicMapShowsOnlyCoarseIncidentAreasAndExactCoordinatesStayRestricted() throws Exception {
        SessionToken citizen = userSession("incident-map-citizen@example.test", "CITIZEN");
        mvc.perform(withJson(citizen.forRequest(post("/api/v1/requests")), Map.of(
                        "category", "FLOOD_RESCUE", "peopleCount", 2, "description", "Private incident detail",
                        "latitude", 22.845641, "longitude", 89.540328)))
                .andExpect(status().isCreated());

        mvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("22.875")))
                .andExpect(content().string(not(containsString("22.845641"))))
                .andExpect(content().string(not(containsString("Private incident detail"))))
                .andExpect(content().string(not(containsString("data-incident-endpoint"))));
        mvc.perform(get("/api/v1/admin/map/emergency-requests").session(citizen.session()))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/admin/map/emergency-requests").session(signIn(ADMIN_EMAIL)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].latitude", hasItem(22.845641)));
    }

    @Test
    void publicPagesRenderAnonymouslyAndAdminDashboardSummaryRequiresAdmin() throws Exception {
        mvc.perform(get("/")).andExpect(status().isOk());
        mvc.perform(get("/alerts")).andExpect(status().isOk());
        mvc.perform(get("/announcements")).andExpect(status().isOk());

        mvc.perform(get(ADMIN_DASHBOARD)).andExpect(status().isUnauthorized());

        SessionToken citizen = userSession("dashboard-citizen@example.test", "CITIZEN");
        mvc.perform(get(ADMIN_DASHBOARD).session(citizen.session())).andExpect(status().isForbidden());

        SessionToken admin = csrfToken(signIn(ADMIN_EMAIL));
        mvc.perform(get(ADMIN_DASHBOARD).session(admin.session()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.activeAlerts").isNumber())
                .andExpect(jsonPath("$.draftAlerts").isNumber())
                .andExpect(jsonPath("$.resolvedAlerts").isNumber());
    }

    private long createAlert(SessionToken admin, Map<String, Object> payload) throws Exception {
        MvcResult result = mvc.perform(withJson(admin.forRequest(post(ALERTS)), payload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("DRAFT"))
                .andReturn();
        return body(result).get("id").asLong();
    }

    private SessionToken userSession(String email, String role) throws Exception {
        mvc.perform(withJson(csrfToken(null).forRequest(post(AUTH + "/register")),
                        Map.of("fullName", "Test User", "email", email, "password", PASSWORD, "role", role)))
                .andExpect(status().isCreated());
        return csrfToken(signIn(email));
    }

    private MockHttpSession signIn(String email) throws Exception {
        MvcResult result = mvc.perform(withJson(csrfToken(null).forRequest(post(AUTH + "/login")),
                        Map.of("email", email, "password", PASSWORD)))
                .andExpect(status().isOk())
                .andReturn();
        return sessionOf(result);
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

    private static Map<String, Object> alertPayload(
            String title, String zoneType, double radiusMeters, double bufferMeters) {
        return Map.of(
                "title", title,
                "disasterType", "FLOOD",
                "severity", "HIGH",
                "description", "Move to higher ground and follow official instructions.",
                "zoneType", zoneType,
                "centerLatitude", new BigDecimal("23.810300"),
                "centerLongitude", new BigDecimal("90.412500"),
                "radiusMeters", radiusMeters,
                "warningBufferMeters", bufferMeters);
    }

    private record SessionToken(MockHttpSession session, String header, String token) {
        MockHttpServletRequestBuilder forRequest(MockHttpServletRequestBuilder request) {
            return request.session(session).header(header, token).with(mockRequest -> {
                mockRequest.setRequestedSessionId(session.getId());
                mockRequest.setRequestedSessionIdFromCookie(true);
                return mockRequest;
            });
        }
    }
}
