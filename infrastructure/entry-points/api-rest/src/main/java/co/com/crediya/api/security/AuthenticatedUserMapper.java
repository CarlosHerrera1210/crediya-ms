package co.com.crediya.api.security;

import co.com.crediya.model.auth.AuthenticatedUser;
import org.springframework.security.oauth2.jwt.Jwt;

public final class AuthenticatedUserMapper {

    public static final String CLAIM_ROLE = "role";
    public static final String CLAIM_DOCUMENT = "documento";

    private AuthenticatedUserMapper() {
    }

    public static AuthenticatedUser from(Jwt jwt) {
        return AuthenticatedUser.builder()
                .email(jwt.getSubject())
                .roleName(jwt.getClaimAsString(CLAIM_ROLE))
                .documentNumber(jwt.getClaimAsString(CLAIM_DOCUMENT))
                .build();
    }
}
