package co.com.crediya.r2dbc;

import co.com.crediya.model.exceptions.DocumentAlreadyRegisteredException;
import co.com.crediya.model.exceptions.EmailAlreadyRegisteredException;
import co.com.crediya.model.exceptions.ValidationException;
import co.com.crediya.model.user.User;
import co.com.crediya.model.user.gateways.UserRepository;
import co.com.crediya.r2dbc.entity.UserData;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;

@Slf4j
@Repository
@RequiredArgsConstructor
public class UserRepositoryAdapter implements UserRepository {

    static final String DOCUMENT_UNIQUE_CONSTRAINT = "uk_usuarios_documento";
    static final String ROLE_FOREIGN_KEY = "fk_usuarios_rol";

    private final UserReactiveRepository repository;

    @Override
    @Transactional
    public Mono<User> save(User user) {
        return repository.save(toData(user))
                .doOnSubscribe(s -> log.debug("Persistiendo usuario con correo {}", user.getEmail()))
                .doOnNext(saved -> log.debug("Usuario persistido con id {}", saved.getId()))
                .map(UserRepositoryAdapter::toDomain)
                // A concurrent request passed the use case checks first; the database constraint rejected this one.
                .onErrorMap(DataIntegrityViolationException.class, e -> translateIntegrityViolation(e, user));
    }

    @Override
    public Mono<Boolean> existsByEmail(String email) {
        return repository.existsByEmail(email);
    }

    @Override
    public Mono<Boolean> existsByDocumentNumber(String documentNumber) {
        return repository.existsByDocumentNumber(documentNumber);
    }

    @Override
    public Flux<User> findAll() {
        return repository.findAll().map(UserRepositoryAdapter::toDomain);
    }

    @Override
    public Mono<User> findById(Long id) {
        return repository.findById(id).map(UserRepositoryAdapter::toDomain);
    }

    @Override
    public Mono<User> findByDocumentNumber(String documentNumber) {
        return repository.findByDocumentNumber(documentNumber).map(UserRepositoryAdapter::toDomain);
    }

    @Override
    public Mono<User> findByEmail(String email) {
        return repository.findByEmail(email).map(UserRepositoryAdapter::toDomain);
    }

    private static RuntimeException translateIntegrityViolation(DataIntegrityViolationException e, User user) {
        log.warn("Violacion de integridad al persistir usuario con correo {}", user.getEmail());
        String detail = String.valueOf(e.getMostSpecificCause().getMessage());
        if (detail.contains(DOCUMENT_UNIQUE_CONSTRAINT)) {
            return new DocumentAlreadyRegisteredException(user.getDocumentNumber());
        }
        if (detail.contains(ROLE_FOREIGN_KEY)) {
            return new ValidationException(List.of("El campo id_rol no corresponde a un rol existente"));
        }
        return new EmailAlreadyRegisteredException(user.getEmail());
    }

    static UserData toData(User user) {
        return UserData.builder()
                .id(user.getId())
                .names(user.getNames())
                .lastNames(user.getLastNames())
                .birthDate(user.getBirthDate())
                .address(user.getAddress())
                .phone(user.getPhone())
                .email(user.getEmail())
                .baseSalary(user.getBaseSalary())
                .documentNumber(user.getDocumentNumber())
                .roleId(user.getRoleId())
                .password(user.getPassword())
                .build();
    }

    static User toDomain(UserData data) {
        return User.builder()
                .id(data.getId())
                .names(data.getNames())
                .lastNames(data.getLastNames())
                .birthDate(data.getBirthDate())
                .address(data.getAddress())
                .phone(data.getPhone())
                .email(data.getEmail())
                .baseSalary(data.getBaseSalary())
                .documentNumber(data.getDocumentNumber())
                .roleId(data.getRoleId())
                .password(data.getPassword())
                .build();
    }
}
