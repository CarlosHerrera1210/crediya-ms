package co.com.crediya.r2dbc;

import co.com.crediya.model.role.Role;
import co.com.crediya.model.role.gateways.RoleRepository;
import co.com.crediya.r2dbc.entity.RoleData;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Mono;

@Repository
@RequiredArgsConstructor
public class RoleRepositoryAdapter implements RoleRepository {

    private final RoleReactiveRepository repository;

    @Override
    public Mono<Boolean> existsById(Integer id) {
        return repository.existsById(id);
    }

    @Override
    public Mono<Role> findById(Integer id) {
        return repository.findById(id).map(RoleRepositoryAdapter::toDomain);
    }

    @Override
    public Mono<Role> findByName(String name) {
        return repository.findByName(name).map(RoleRepositoryAdapter::toDomain);
    }

    private static Role toDomain(RoleData data) {
        return Role.builder()
                .id(data.getId())
                .name(data.getName())
                .description(data.getDescription())
                .build();
    }
}
