package cz.muni.fi.pa165.banking.currency.config;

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
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.web.SecurityFilterChain;

import java.util.Objects;

/**
 * OAuth2 Resource Server protection for currency-service.
 * Two scopes: test_read for safe reads, test_write for state-changing operations.
 * The custom JwtDecoder accepts the "at+jwt" type (RFC 9068) issued by MUNI's IdP.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private static final String READ_SCOPE = "SCOPE_test_read";
    private static final String WRITE_SCOPE = "SCOPE_test_write";

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers(
                                "/swagger-ui/**",
                                "/swagger-ui.html",
                                "/v3/api-docs/**",
                                "/actuator/health",
                                "/actuator/health/**",
                                "/actuator/info",
                                "/actuator/prometheus"
                        ).permitAll()
                        .requestMatchers(HttpMethod.GET, "/currencies/**").hasAuthority(READ_SCOPE)
                        .requestMatchers(HttpMethod.GET, "/exchange-rates/**").hasAuthority(READ_SCOPE)
                        .requestMatchers(HttpMethod.POST, "/currencies/**").hasAuthority(WRITE_SCOPE)
                        .requestMatchers(HttpMethod.POST, "/exchange-rates/**").hasAuthority(WRITE_SCOPE)
                        .requestMatchers(HttpMethod.DELETE, "/currencies/**").hasAuthority(WRITE_SCOPE)
                        .requestMatchers(HttpMethod.DELETE, "/exchange-rates/**").hasAuthority(WRITE_SCOPE)
                        .requestMatchers("/admin/**").hasAuthority(WRITE_SCOPE)
                        .anyRequest().authenticated()
                )
                .oauth2ResourceServer(oauth2 -> oauth2.jwt(Customizer.withDefaults()))
                .build();
    }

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
