package co.com.crediya.r2dbc;

import co.com.crediya.r2dbc.entity.RoleData;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import reactor.core.publisher.Mono;

public interface RoleReactiveRepository extends ReactiveCrudRepository<RoleData, Integer> {

    Mono<RoleData> findByName(String name);
}
