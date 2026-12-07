package com.esd.erp.config;

import com.esd.erp.security.RoleMappingOidcUserService;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.www.BasicAuthenticationFilter;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;
import org.springframework.security.web.util.matcher.AntPathRequestMatcher;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Security:
 *  - Google OAuth2 / OpenID Connect login (session based)
 *  - RBAC with ROLE_ADMIN and ROLE_USER (URL rules here + @PreAuthorize on controllers)
 *  - CSRF protection with a cookie readable by the React app (XSRF-TOKEN)
 *  - JSON 401 / 403 responses for the REST API instead of HTML redirects
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    private final RoleMappingOidcUserService oidcUserService;
    private final ObjectMapper objectMapper;
    private final String frontendUrl;

    public SecurityConfig(RoleMappingOidcUserService oidcUserService, ObjectMapper objectMapper,
                          @Value("${app.frontend-url}") String frontendUrl) {
        this.oidcUserService = oidcUserService;
        this.objectMapper = objectMapper;
        this.frontendUrl = frontendUrl;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        CsrfTokenRequestAttributeHandler csrfHandler = new CsrfTokenRequestAttributeHandler();

        http
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/api/auth/me", "/error").permitAll()
                .requestMatchers("/oauth2/**", "/login/**").permitAll()
                .requestMatchers("/api/admin/**").hasRole("ADMIN")
                .requestMatchers("/api/**").authenticated()
                .anyRequest().permitAll())

            .oauth2Login(oauth -> oauth
                .userInfoEndpoint(ui -> ui.oidcUserService(oidcUserService))
                .defaultSuccessUrl(frontendUrl + "/", true)
                .failureUrl(frontendUrl + "/login?error=oauth"))

            .logout(logout -> logout
                .logoutRequestMatcher(new AntPathRequestMatcher("/api/auth/logout", "POST"))
                .logoutSuccessHandler((req, res, auth) -> res.setStatus(HttpStatus.OK.value()))
                .invalidateHttpSession(true)
                .deleteCookies("JSESSIONID"))

            .csrf(csrf -> csrf
                .csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse())
                .csrfTokenRequestHandler(csrfHandler))
            .addFilterAfter(new CsrfCookieFilter(), BasicAuthenticationFilter.class)

            .exceptionHandling(ex -> ex
                // REST API: return 401 JSON instead of redirecting to Google
                .defaultAuthenticationEntryPointFor(
                    (req, res, e) -> writeError(res, req, HttpStatus.UNAUTHORIZED,
                        "You are not logged in. Please sign in with Google."),
                    new AntPathRequestMatcher("/api/**"))
                .accessDeniedHandler((req, res, e) -> writeError(res, req, HttpStatus.FORBIDDEN,
                    "You do not have permission to perform this action")));

        return http.build();
    }

    private void writeError(HttpServletResponse res, HttpServletRequest req, HttpStatus status, String message)
            throws IOException {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("timestamp", LocalDateTime.now().toString());
        body.put("status", status.value());
        body.put("error", status.getReasonPhrase());
        body.put("message", message);
        body.put("path", req.getRequestURI());
        res.setStatus(status.value());
        res.setContentType(MediaType.APPLICATION_JSON_VALUE);
        objectMapper.writeValue(res.getOutputStream(), body);
    }

    /** Forces the deferred CSRF token to load so the XSRF-TOKEN cookie is always sent to the SPA. */
    static final class CsrfCookieFilter extends OncePerRequestFilter {
        @Override
        protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                        FilterChain chain) throws ServletException, IOException {
            CsrfToken token = (CsrfToken) request.getAttribute(CsrfToken.class.getName());
            if (token != null) {
                token.getToken();
            }
            chain.doFilter(request, response);
        }
    }
}
