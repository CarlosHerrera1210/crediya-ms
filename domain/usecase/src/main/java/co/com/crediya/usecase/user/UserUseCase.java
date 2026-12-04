package co.com.crediya.usecase.user;

import co.com.crediya.model.auth.AuthenticatedUser;
import co.com.crediya.model.auth.gateways.PasswordEncoderGateway;
import co.com.crediya.model.exceptions.DocumentAlreadyRegisteredException;
import co.com.crediya.model.exceptions.EmailAlreadyRegisteredException;
import co.com.crediya.model.exceptions.ForbiddenOperationException;
import co.com.crediya.model.exceptions.UserNotFoundException;
import co.com.crediya.model.exceptions.ValidationException;
import co.com.crediya.model.role.Role;
import co.com.crediya.model.role.gateways.RoleRepository;
import co.com.crediya.model.user.User;
import co.com.crediya.model.user.gateways.UserRepository;
import lombok.RequiredArgsConstructor;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.logging.Level;
import java.util.logging.Logger;

@RequiredArgsConstructor
public class UserUseCase {

    private static final Logger LOG = Logger.getLogger(UserUseCase.class.getName());

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoderGateway passwordEncoder;

    public Mono<User> registerUser(User user) {
        return Mono.fromCallable(() -> {
                    User normalized = normalize(user);
                    LOG.log(Level.INFO, "Iniciando registro de usuario con correo {0}", normalized.getEmail());
                    UserValidator.validate(normalized);
                    return normalized;
                })
                .flatMap(this::ensureEmailIsAvailable)
                .flatMap(this::ensureDocumentIsAvailable)
                .flatMap(normalized -> resolveRoleId(normalized.getRoleId())
                        .map(roleId -> normalized.toBuilder().roleId(roleId).build()))
                .flatMap(this::hashPassword)
                .flatMap(userRepository::save)
                .doOnNext(saved -> LOG.log(Level.INFO, "Usuario registrado exitosamente con id {0}", saved.getId()));
    }

    public Flux<User> listUsers() {
        return userRepository.findAll()
                .doOnComplete(() -> LOG.log(Level.INFO, "Consulta de usuarios completada"));
    }

    public Mono<User> getUserById(Long id) {
        return userRepository.findById(id)
                .switchIfEmpty(Mono.defer(() -> {
                    LOG.log(Level.WARNING, "Consulta rechazada: no existe usuario con id {0}", id);
                    return Mono.error(new UserNotFoundException(id));
                }));
    }

    /**
     * Used by other microservices (e.g. solicitudes) to validate that a client is registered.
     * Administrators and advisors can look up any document; a client only its own.
     */
    public Mono<User> getUserByDocumentNumber(String documentNumber, AuthenticatedUser requester) {
        String document = documentNumber == null ? null : documentNumber.trim();
        if (requester.hasRole(Role.CLIENT) && !Objects.equals(document, requester.getDocumentNumber())) {
            LOG.log(Level.WARNING, "Consulta rechazada: el cliente {0} intento consultar otro documento",
                    requester.getEmail());
            return Mono.error(new ForbiddenOperationException(
                    "Un cliente solo puede consultar su propia información"));
        }
        return userRepository.findByDocumentNumber(document)
                .switchIfEmpty(Mono.defer(() -> {
                    LOG.log(Level.WARNING, "Consulta rechazada: no existe usuario con documento {0}", document);
                    return Mono.error(UserNotFoundException.byDocumentNumber(document));
                }));
    }

    private Mono<User> ensureEmailIsAvailable(User user) {
        return userRepository.existsByEmail(user.getEmail())
                .flatMap(exists -> {
                    if (Boolean.TRUE.equals(exists)) {
                        LOG.log(Level.WARNING, "Registro rechazado: el correo {0} ya existe", user.getEmail());
                        return Mono.error(new EmailAlreadyRegisteredException(user.getEmail()));
                    }
                    return Mono.just(user);
                });
    }

    private Mono<User> ensureDocumentIsAvailable(User user) {
        if (user.getDocumentNumber() == null) {
            return Mono.just(user);
        }
        return userRepository.existsByDocumentNumber(user.getDocumentNumber())
                .flatMap(exists -> {
                    if (Boolean.TRUE.equals(exists)) {
                        LOG.log(Level.WARNING, "Registro rechazado: el documento {0} ya existe",
                                user.getDocumentNumber());
                        return Mono.error(new DocumentAlreadyRegisteredException(user.getDocumentNumber()));
                    }
                    return Mono.just(user);
                });
    }

    /**
     * Returns the requested role if it exists, or the default role when none was requested.
     */
    private Mono<Integer> resolveRoleId(Integer requestedRoleId) {
        if (requestedRoleId == null) {
            return roleRepository.findByName(Role.DEFAULT_ROLE_NAME)
                    .map(Role::getId)
                    .switchIfEmpty(Mono.error(() -> new IllegalStateException(
                            "No existe el rol por defecto " + Role.DEFAULT_ROLE_NAME + " en la base de datos")));
        }
        return roleRepository.existsById(requestedRoleId)
                .flatMap(exists -> {
                    if (Boolean.TRUE.equals(exists)) {
                        return Mono.just(requestedRoleId);
                    }
                    LOG.log(Level.WARNING, "Registro rechazado: el rol {0} no existe", requestedRoleId);
                    return Mono.error(new ValidationException(
                            List.of("El campo id_rol no corresponde a un rol existente")));
                });
    }

    private Mono<User> hashPassword(User user) {
        // BCrypt is CPU intensive: keep it off the event loop.
        return Mono.fromCallable(() -> user.toBuilder().password(passwordEncoder.encode(user.getPassword())).build())
                .subscribeOn(Schedulers.boundedElastic());
    }

    private static User normalize(User user) {
        return user.toBuilder()
                .id(null)
                .names(trim(user.getNames()))
                .lastNames(trim(user.getLastNames()))
                .address(trim(user.getAddress()))
                .phone(trim(user.getPhone()))
                .documentNumber(trimToNull(user.getDocumentNumber()))
                .email(normalizeEmail(user.getEmail()))
                .build();
    }

    static String normalizeEmail(String email) {
        return email == null ? null : email.trim().toLowerCase(Locale.ROOT);
    }

    private static String trim(String value) {
        return value == null ? null : value.trim();
    }

    /**
     * Blank optional values are stored as null so the unique constraint does not treat them as duplicates.
     */
    private static String trimToNull(String value) {
        String trimmed = trim(value);
        return trimmed == null || trimmed.isEmpty() ? null : trimmed;
    }
}
