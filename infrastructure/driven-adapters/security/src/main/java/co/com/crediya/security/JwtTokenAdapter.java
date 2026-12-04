package co.com.crediya.security;

import co.com.crediya.model.auth.AuthToken;
import co.com.crediya.model.auth.gateways.TokenGateway;
import co.com.crediya.model.role.Role;
import co.com.crediya.model.user.User;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;

/**
 * Issues HS256-signed JWTs. Other microservices validate them with the same shared secret.
 */
@Slf4j
@Component
public class JwtTokenAdapter implements TokenGateway {

    public static final String CLAIM_ROLE = "role";
    public static final String CLAIM_DOCUMENT = "documento";
    public static final String CLAIM_USER_ID = "user_id";
    static final int MIN_SECRET_BYTES = 32;

    private final JwtEncoder encoder;
    private final String issuer;
    private final long expirationSeconds;
    private final Clock clock;

    @Autowired
    public JwtTokenAdapter(@Value("${security.jwt.secret}") String secret,
                           @Value("${security.jwt.issuer}") String issuer,
                           @Value("${security.jwt.expiration-minutes}") long expirationMinutes) {
        this(secret, issuer, expirationMinutes, Clock.systemUTC());
    }

    JwtTokenAdapter(String secret, String issuer, long expirationMinutes, Clock clock) {
        this.encoder = NimbusJwtEncoder.withSecretKey(secretKey(secret)).build();
        this.issuer = issuer;
        this.expirationSeconds = expirationMinutes * 60;
        this.clock = clock;
    }

    @Override
    public AuthToken generate(User user, Role role) {
        Instant now = clock.instant();
        JwtClaimsSet.Builder claims = JwtClaimsSet.builder()
                .issuer(issuer)
                .subject(user.getEmail())
                .issuedAt(now)
                .expiresAt(now.plusSeconds(expirationSeconds))
                .claim(CLAIM_USER_ID, user.getId())
                .claim(CLAIM_ROLE, role.getName());
        if (user.getDocumentNumber() != null) {
            claims.claim(CLAIM_DOCUMENT, user.getDocumentNumber());
        }

        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        String token = encoder.encode(JwtEncoderParameters.from(header, claims.build())).getTokenValue();
        log.debug("Token emitido para {} con rol {}", user.getEmail(), role.getName());
        return new AuthToken(token, expirationSeconds);
    }

    static SecretKey secretKey(String secret) {
        byte[] bytes = secret == null ? new byte[0] : secret.getBytes(StandardCharsets.UTF_8);
        if (bytes.length < MIN_SECRET_BYTES) {
            throw new IllegalStateException(
                    "security.jwt.secret debe tener al menos " + MIN_SECRET_BYTES + " bytes para HS256");
        }
        return new SecretKeySpec(bytes, "HmacSHA256");
    }
}
