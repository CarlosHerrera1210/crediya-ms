package co.com.crediya.model.auth;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

/**
 * The user that is calling the API, taken from its access token.
 */
@Getter
@Builder
@AllArgsConstructor
public class AuthenticatedUser {
    private final String email;
    private final String roleName;
    private final String documentNumber;

    public boolean hasRole(String role) {
        return role.equals(roleName);
    }
}
