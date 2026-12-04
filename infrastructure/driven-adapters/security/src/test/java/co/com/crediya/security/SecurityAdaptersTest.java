package co.com.crediya.security;

import co.com.crediya.model.auth.AuthToken;
import co.com.crediya.model.role.Role;
import co.com.crediya.model.user.User;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.core.env.MapPropertySource;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SecurityAdaptersTest {

    private static final String SECRET = "test-secret-with-at-least-32-bytes-1234";

    @Test
    void shouldHashAndVerifyPasswords() {
        BCryptPasswordEncoderAdapter encoder = new BCryptPasswordEncoderAdapter();

        String hash = encoder.encode("Secreta123");

        assertNotEquals("Secreta123", hash);
        assertTrue(encoder.matches("Secreta123", hash));
        assertFalse(encoder.matches("otra", hash));
    }

    @Test
    void shouldIssueSignedTokenWithRoleAndDocumentClaims() {
        // Clock in the future-safe "now" so the decoder's expiry check passes.
        JwtTokenAdapter adapter = new JwtTokenAdapter(SECRET, "crediya-test", 60, Clock.systemUTC());
        User user = User.builder().id(5L).email("cliente@mail.com").documentNumber("1020304050").build();

        AuthToken token = adapter.generate(user, Role.builder().id(3).name(Role.CLIENT).build());

        Jwt jwt = NimbusJwtDecoder.withSecretKey(JwtTokenAdapter.secretKey(SECRET))
                .macAlgorithm(MacAlgorithm.HS256).build()
                .decode(token.getToken());
        assertEquals(3600, token.getExpiresInSeconds());
        assertEquals("cliente@mail.com", jwt.getSubject());
        assertEquals("crediya-test", jwt.getClaimAsString("iss"));
        assertEquals("CLIENTE", jwt.getClaimAsString(JwtTokenAdapter.CLAIM_ROLE));
        assertEquals("1020304050", jwt.getClaimAsString(JwtTokenAdapter.CLAIM_DOCUMENT));
        assertEquals(5L, ((Number) jwt.getClaim(JwtTokenAdapter.CLAIM_USER_ID)).longValue());
        assertEquals(3600, jwt.getExpiresAt().getEpochSecond() - jwt.getIssuedAt().getEpochSecond());
    }

    @Test
    void shouldOmitDocumentClaimWhenUserHasNoDocument() {
        JwtTokenAdapter adapter = new JwtTokenAdapter(SECRET, "crediya-test", 60,
                Clock.fixed(Instant.now(), ZoneOffset.UTC));

        AuthToken token = adapter.generate(User.builder().id(1L).email("admin@crediya.com").build(),
                Role.builder().id(1).name(Role.ADMIN).build());

        Jwt jwt = NimbusJwtDecoder.withSecretKey(JwtTokenAdapter.secretKey(SECRET))
                .macAlgorithm(MacAlgorithm.HS256).build()
                .decode(token.getToken());
        assertNull(jwt.getClaimAsString(JwtTokenAdapter.CLAIM_DOCUMENT));
        assertEquals("ADMIN", jwt.getClaimAsString(JwtTokenAdapter.CLAIM_ROLE));
    }

    @Test
    void shouldRejectShortSecret() {
        assertThrows(IllegalStateException.class, () -> new JwtTokenAdapter("corto", "iss", 60, Clock.systemUTC()));
    }

    @Test
    void shouldBeCreatedBySpringFromConfiguration() {
        try (AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext()) {
            context.getEnvironment().getPropertySources().addFirst(new MapPropertySource("test", Map.of(
                    "security.jwt.secret", SECRET,
                    "security.jwt.issuer", "crediya-test",
                    "security.jwt.expiration-minutes", "60")));
            context.register(JwtTokenAdapter.class, BCryptPasswordEncoderAdapter.class);
            context.refresh();

            assertNotNull(context.getBean(JwtTokenAdapter.class).generate(
                    User.builder().id(1L).email("admin@crediya.com").build(),
                    Role.builder().id(1).name(Role.ADMIN).build()).getToken());
        }
    }
}
