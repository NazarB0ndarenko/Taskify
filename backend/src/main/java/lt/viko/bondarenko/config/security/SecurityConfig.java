package lt.viko.bondarenko.config.security;

import lt.viko.bondarenko.config.security.oauth.OAuth2LoginFailureHandler;
import lt.viko.bondarenko.config.security.oauth.OAuth2LoginSuccessHandler;
import lt.viko.bondarenko.enums.Role;
import lt.viko.bondarenko.util.JwtAuthenticationFilter;
import lt.viko.bondarenko.util.SecurityUser;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import org.springframework.security.authorization.AuthorityAuthorizationManager;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.authorization.AuthorizationManager;
import org.springframework.security.authorization.AuthorizationManagers;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;
import org.springframework.security.web.authentication.Http403ForbiddenEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.Arrays;
import java.util.List;
import java.util.Set;

@Configuration
@EnableWebSecurity
@RequiredArgsConstructor
public class SecurityConfig {

        private final JwtAuthenticationFilter jwtAuthenticationFilter;
        private final OAuth2LoginSuccessHandler oAuth2LoginSuccessHandler;
        private final OAuth2LoginFailureHandler oAuth2LoginFailureHandler;

        @Value("${app.frontend.url}")
        private String frontendUrl;

        @Bean
        public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
                http.cors(cors -> cors.configurationSource(corsConfigurationSource()))
                        .csrf(AbstractHttpConfigurer::disable)
                        .authorizeHttpRequests(authorize -> authorize
                                .requestMatchers("/api/v1/login/**", "/api/v1/sign-up/**",
                                        "/oauth2/authorization/**", "/login/oauth2/code/**",
                                        "/api/v1/payments/webhook",
                                        "/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html")
                                .permitAll()
                                .requestMatchers("/api/v1/identity/**")
                                .authenticated()
                                // the only things an account with an unverified email may do
                                .requestMatchers("/api/v1/user/email-request",
                                        "/api/v1/user/email-code/**")
                                .access(unverifiedAccount())
                                // everything else needs the role AND a verified email
                                .requestMatchers("/api/v1/user/**", "/api/v1/projects/**",
                                        "/api/v1/tasks/**", "/api/v1/notifications/**",
                                        "/api/v1/payments/create-checkout-session", "/api/v1/report/**")
                                .access(verified(Role.USER))
                                .requestMatchers("/api/v1/admin-dashboard/**").access(verified(Role.ADMIN))
                                .requestMatchers("/api/v1/moderator-dashboard/**").access(verified(Role.MODERATOR))
                                .anyRequest()
                                .denyAll())
                        // Google sign-in (authorization-code flow). Spring validates the state parameter, the
                        // nonce and the ID token (signature, issuer, audience = our client ID, expiry).
                        // A short-lived HTTP session only carries the authorization request between the two
                        // redirects; the handlers invalidate it and hand an application JWT to the frontend.
                        .oauth2Login(oauth -> oauth
                                .successHandler(oAuth2LoginSuccessHandler)
                                .failureHandler(oAuth2LoginFailureHandler))
                        // Keep answering unauthenticated API calls with 403 instead of oauth2Login's default
                        // redirect to Google, which XHR clients cannot follow.
                        .exceptionHandling(exceptions -> exceptions
                                .authenticationEntryPoint(new Http403ForbiddenEntryPoint()))
                        .sessionManagement(session -> session
                                .sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                        .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

                return http.build();
        }

        /** Role-based access that additionally requires a verified email (see {@link SecurityUser#EMAIL_VERIFIED}). */
        static AuthorizationManager<RequestAuthorizationContext> verified(Role role) {
                return AuthorizationManagers.allOf(
                        AuthorityAuthorizationManager.hasRole(role.name()),
                        AuthorityAuthorizationManager.hasAuthority(SecurityUser.EMAIL_VERIFIED));
        }

        /** Signed-in, not disabled accounts whose email is not verified yet. */
        static AuthorizationManager<RequestAuthorizationContext> unverifiedAccount() {
                return (authentication, context) -> {
                        Authentication auth = authentication.get();
                        boolean signedIn = auth != null && auth.isAuthenticated()
                                && auth.getPrincipal() instanceof SecurityUser;
                        Set<String> authorities = signedIn
                                ? AuthorityUtils.authorityListToSet(auth.getAuthorities())
                                : Set.of();
                        return new AuthorizationDecision(signedIn
                                && !authorities.contains(SecurityUser.EMAIL_VERIFIED)
                                && !authorities.contains(Role.DISABLED.getAuthority()));
                };
        }

        @Bean
        public CorsConfigurationSource corsConfigurationSource() {
                CorsConfiguration configuration = new CorsConfiguration();
                configuration.setAllowedOrigins(List.of(frontendUrl));
                configuration.setAllowedMethods(Arrays.asList("GET", "POST", "PUT", "DELETE", "OPTIONS"));
                configuration.setAllowedHeaders(List.of("*"));
                configuration.setAllowCredentials(true);

                UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
                source.registerCorsConfiguration("/**", configuration);
                return source;
        }
}
