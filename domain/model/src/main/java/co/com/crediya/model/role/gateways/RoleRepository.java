package co.com.crediya.model.role.gateways;

import co.com.crediya.model.role.Role;
import reactor.core.publisher.Mono;

public interface RoleRepository {

    Mono<Boolean> existsById(Integer id);

    Mono<Role> findById(Integer id);

    Mono<Role> findByName(String name);
}
