package co.com.crediya.model.auth.gateways;

import co.com.crediya.model.auth.AuthToken;
import co.com.crediya.model.role.Role;
import co.com.crediya.model.user.User;

public interface TokenGateway {

    AuthToken generate(User user, Role role);
}
