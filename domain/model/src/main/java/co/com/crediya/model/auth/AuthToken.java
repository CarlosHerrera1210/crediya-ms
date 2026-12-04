package co.com.crediya.model.auth;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

/**
 * Signed access token issued after a successful login.
 */
@Getter
@Builder
@AllArgsConstructor
public class AuthToken {
    private final String token;
    private final long expiresInSeconds;
}
