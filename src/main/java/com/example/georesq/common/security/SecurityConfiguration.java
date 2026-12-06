package com.example.georesq.common.security;

import static org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher.pathPattern;

import java.util.List;
import java.util.Set;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.LoginUrlAuthenticationEntryPoint;
import org.springframework.security.web.authentication.logout.HttpStatusReturningLogoutSuccessHandler;
import org.springframework.security.web.authentication.session.ChangeSessionIdAuthenticationStrategy;
import org.springframework.security.web.authentication.session.CompositeSessionAuthenticationStrategy;
import org.springframework.security.web.authentication.session.SessionAuthenticationStrategy;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CsrfAuthenticationStrategy;
import org.springframework.security.web.csrf.HttpSessionCsrfTokenRepository;
import org.springframework.security.web.savedrequest.HttpSessionRequestCache;
import org.springframework.security.web.util.matcher.AndRequestMatcher;
import org.springframework.security.web.util.matcher.MediaTypeRequestMatcher;
import org.springframework.security.web.util.matcher.NegatedRequestMatcher;
import org.springframework.security.web.util.matcher.OrRequestMatcher;

@Configuration
@EnableMethodSecurity
public class SecurityConfiguration {
    @Bean
    PasswordEncoder passwordEncoder() {
        return new AccountPasswordEncoder();
    }

    @Bean
    AuthenticationManager authenticationManager(UserDetailsService accounts, PasswordEncoder passwords) {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider(accounts);
        provider.setPasswordEncoder(passwords);
        return new ProviderManager(provider);
    }

    @Bean
    HttpSessionCsrfTokenRepository csrfTokens() {
        return new HttpSessionCsrfTokenRepository();
    }

    @Bean
    SecurityContextRepository securityContexts() {
        return new HttpSessionSecurityContextRepository();
    }

    @Bean
    SessionAuthenticationStrategy apiLoginSessionStrategy(HttpSessionCsrfTokenRepository csrfTokens) {
        return new CompositeSessionAuthenticationStrategy(List.of(
                new ChangeSessionIdAuthenticationStrategy(), new CsrfAuthenticationStrategy(csrfTokens)));
    }

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, AuthenticationManager authenticationManager,
            SecurityContextRepository securityContexts, HttpSessionCsrfTokenRepository csrfTokens) {
        var api = pathPattern("/api/v1/**");
        var apiLogout = pathPattern(HttpMethod.POST, "/api/v1/auth/logout");
        var browserLogout = pathPattern(HttpMethod.POST, "/logout");
        var browserRequestCache = new HttpSessionRequestCache();
        var browser = new NegatedRequestMatcher(api);
        var htmlPage = new MediaTypeRequestMatcher(MediaType.TEXT_HTML);
        htmlPage.setIgnoredMediaTypes(Set.of(MediaType.ALL));
        browserRequestCache.setRequestMatcher(
                new AndRequestMatcher(browser, pathPattern(HttpMethod.GET, "/**"), htmlPage));

        http.authenticationManager(authenticationManager)
                .securityContext(context -> context.securityContextRepository(securityContexts))
                .csrf(csrf -> csrf.csrfTokenRepository(csrfTokens))
                .authorizeHttpRequests(access -> access
                        .requestMatchers("/", "/alerts", "/announcements", "/error", "/register",
                                "/actuator/health", "/favicon.ico", "/css/**", "/js/**", "/images/**")
                        .permitAll()
                        .requestMatchers(HttpMethod.GET, "/login", "/api/v1/auth/csrf", "/api/v1/public/**")
                        .permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/auth/register", "/api/v1/auth/login").permitAll()
                        .requestMatchers("/api/v1/admin/**", "/admin/**",
                                "/api/v1/alerts", "/api/v1/alerts/**",
                                "/api/v1/announcements", "/api/v1/announcements/**")
                        .hasRole("ADMIN")
                        .requestMatchers("/api/v1/admin/**", "/admin/**", "/missions/admin/**").hasRole("ADMIN")
                        .requestMatchers("/api/v1/requests/**", "/requests/**").hasAnyRole("CITIZEN", "ADMIN")
                        .requestMatchers("/api/v1/missions/mine/**").hasRole("RESCUE_TEAM")
                        .requestMatchers("/api/v1/missions/**", "/missions/**", "/ws/**").authenticated()
                        .requestMatchers("/teams/**").hasRole("RESCUE_TEAM")
                        .requestMatchers("/api/v1/teams", "/api/v1/teams/**")
                        .hasAnyRole("ADMIN", "RESCUE_TEAM")
                        .anyRequest().authenticated())
                .requestCache(cache -> cache.requestCache(browserRequestCache))
                .exceptionHandling(errors -> errors
                        .defaultAuthenticationEntryPointFor(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED), api)
                        .defaultAuthenticationEntryPointFor(new LoginUrlAuthenticationEntryPoint("/login"), browser))
                .formLogin(login -> login.loginPage("/login").loginProcessingUrl("/login")
                        .usernameParameter("email").defaultSuccessUrl("/account").permitAll())
                .logout(logout -> logout.logoutRequestMatcher(new OrRequestMatcher(apiLogout, browserLogout))
                        .defaultLogoutSuccessHandlerFor(
                                new HttpStatusReturningLogoutSuccessHandler(HttpStatus.NO_CONTENT), apiLogout));

        return http.build();
    }
}
