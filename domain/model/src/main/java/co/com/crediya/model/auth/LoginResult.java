package co.com.crediya.model.auth;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
@AllArgsConstructor
public class LoginResult {
    private final AuthToken token;
    private final String email;
    private final String roleName;
}
