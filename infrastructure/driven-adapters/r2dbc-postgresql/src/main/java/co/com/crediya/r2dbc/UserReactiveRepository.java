package co.com.crediya.r2dbc;

import co.com.crediya.r2dbc.entity.UserData;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import reactor.core.publisher.Mono;

public interface UserReactiveRepository extends ReactiveCrudRepository<UserData, Long> {

    Mono<Boolean> existsByEmail(String email);

    Mono<Boolean> existsByDocumentNumber(String documentNumber);

    Mono<UserData> findByEmail(String email);

    Mono<UserData> findByDocumentNumber(String documentNumber);
}
