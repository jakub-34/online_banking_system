package cz.muni.fi.pa165.banking.transaction.config;

import org.springframework.boot.security.oauth2.server.resource.autoconfigure.OAuth2ResourceServerProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.web.SecurityFilterChain;

import java.util.Objects;

/**
 * OAuth2 Resource Server protection for transaction-service.
 * <p>
 * Aligns with the security seminar: JWT validation against the MUNI identity
 * provider. Two scopes: test_read for safe reads, test_write for state-changing
 * operations. CSRF is disabled because this is a stateless REST API
 * authenticated via Bearer tokens. The custom JwtDecoder accepts the
 * "at+jwt" type defined in RFC 9068 (the format MUNI's IdP issues), which
 * Spring Boot's default validator rejects.
 */
@Configuration
public class SecurityConfig {

    private static final String READ_SCOPE = "SCOPE_test_read";
    private static final String WRITE_SCOPE = "SCOPE_test_write";

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http
                // Stateless REST + Bearer tokens: no session means no CSRF surface.
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(authorize -> authorize
                        // Swagger UI, OpenAPI spec, and selected actuator endpoints are public.
                        // /actuator/prometheus is open so Prometheus can scrape without a Bearer
                        // token; acceptable for the school project since the metric values do
                        // not leak sensitive data and the endpoint is reachable only inside the
                        // docker-compose network.
                        .requestMatchers(
                                "/swagger-ui/**",
                                "/swagger-ui.html",
                                "/v3/api-docs/**",
                                "/actuator/health",
                                "/actuator/health/**",
                                "/actuator/info",
                                "/actuator/prometheus"
                        ).permitAll()
                        .requestMatchers(HttpMethod.GET, "/transactions/**").hasAuthority(READ_SCOPE)
                        .requestMatchers(HttpMethod.GET, "/scheduled-payments/**").hasAuthority(READ_SCOPE)
                        .requestMatchers(HttpMethod.POST, "/transactions/**").hasAuthority(WRITE_SCOPE)
                        .requestMatchers(HttpMethod.POST, "/scheduled-payments/**").hasAuthority(WRITE_SCOPE)
                        .requestMatchers(HttpMethod.PUT, "/transactions/**").hasAuthority(WRITE_SCOPE)
                        .requestMatchers(HttpMethod.PUT, "/scheduled-payments/**").hasAuthority(WRITE_SCOPE)
                        .requestMatchers(HttpMethod.DELETE, "/transactions/**").hasAuthority(WRITE_SCOPE)
                        .requestMatchers(HttpMethod.DELETE, "/scheduled-payments/**").hasAuthority(WRITE_SCOPE)
                        .requestMatchers("/admin/**").hasAuthority(WRITE_SCOPE)
                        .anyRequest().authenticated()
                )
                .oauth2ResourceServer(oauth2 -> oauth2.jwt(Customizer.withDefaults()))
                .build();
    }

    /**
     * Validates JWT access tokens with RFC 9068 ("at+jwt" type), as issued by
     * the MUNI OIDC provider. Disabled in tests so {@code TestSecurityConfig}
     * can supply its own stub decoder without contacting the IdP.
     */
    @Bean
    @Profile("!test")
    public JwtDecoder jwtDecoder(OAuth2ResourceServerProperties props) {
        String issuer = Objects.requireNonNull(props.getJwt().getIssuerUri());
        String audience = props.getJwt().getAudiences().getFirst();
        OAuth2TokenValidator<Jwt> atJwtValidator = JwtValidators.createAtJwtValidator()
                .clientId(audience)
                .audience(audience)
                .issuer(issuer)
                .build();
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withIssuerLocation(issuer).build();
        decoder.setJwtValidator(atJwtValidator);
        return decoder;
    }
}
