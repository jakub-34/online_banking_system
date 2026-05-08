package cz.muni.fi.pa165.banking.transaction.util;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;

import java.time.Instant;
import java.util.Map;

/**
 * Provides a no-op JwtDecoder so tests do not contact the real identity
 * provider. Authentication in tests is supplied via
 * {@code SecurityMockMvcRequestPostProcessors.jwt(...)}, which bypasses the
 * decoder entirely; this bean exists only so the OAuth2 auto-configuration
 * has a JwtDecoder to wire.
 */
@TestConfiguration
public class TestSecurityConfig {

    @Bean
    @Primary
    public JwtDecoder testJwtDecoder() {
        return token -> Jwt.withTokenValue(token)
                .header("alg", "none")
                .claim("sub", "test-user")
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(60))
                .claims(c -> c.putAll(Map.of()))
                .build();
    }
}
