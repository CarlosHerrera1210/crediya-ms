package co.com.crediya.usecase.login;

import co.com.crediya.model.auth.LoginResult;
import co.com.crediya.model.auth.gateways.PasswordEncoderGateway;
import co.com.crediya.model.auth.gateways.TokenGateway;
import co.com.crediya.model.exceptions.InvalidCredentialsException;
import co.com.crediya.model.exceptions.ValidationException;
import co.com.crediya.model.role.gateways.RoleRepository;
import co.com.crediya.model.user.User;
import co.com.crediya.model.user.gateways.UserRepository;
import lombok.RequiredArgsConstructor;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Authenticates a user by email and password and issues an access token.
 * There is no limit on the number of attempts.
 */
@RequiredArgsConstructor
public class LoginUseCase {

    private static final Logger LOG = Logger.getLogger(LoginUseCase.class.getName());

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoderGateway passwordEncoder;
    private final TokenGateway tokenGateway;

    public Mono<LoginResult> login(String email, String password) {
        return Mono.fromCallable(() -> validateCredentials(email, password))
                .doOnNext(normalizedEmail -> LOG.log(Level.INFO, "Intento de inicio de sesion para {0}",
                        normalizedEmail))
                .flatMap(userRepository::findByEmail)
                .filterWhen(user -> passwordMatches(password, user))
                .switchIfEmpty(Mono.defer(() -> {
                    // Same answer for unknown email and wrong password, so accounts cannot be enumerated.
                    LOG.log(Level.WARNING, "Inicio de sesion rechazado para {0}", normalizeEmail(email));
                    return Mono.error(new InvalidCredentialsException());
                }))
                .flatMap(this::issueToken)
                .doOnNext(result -> LOG.log(Level.INFO, "Inicio de sesion exitoso para {0} con rol {1}",
                        new Object[]{result.getEmail(), result.getRoleName()}));
    }

    private Mono<Boolean> passwordMatches(String rawPassword, User user) {
        if (user.getPassword() == null) {
            // Users created before passwords existed cannot log in until they get one.
            return Mono.just(false);
        }
        return Mono.fromCallable(() -> passwordEncoder.matches(rawPassword, user.getPassword()))
                .subscribeOn(Schedulers.boundedElastic());
    }

    private Mono<LoginResult> issueToken(User user) {
        return roleRepository.findById(user.getRoleId())
                .switchIfEmpty(Mono.error(() -> new IllegalStateException(
                        "El usuario " + user.getId() + " tiene un rol inexistente")))
                .map(role -> LoginResult.builder()
                        .token(tokenGateway.generate(user, role))
                        .email(user.getEmail())
                        .roleName(role.getName())
                        .build());
    }

    private static String validateCredentials(String email, String password) {
        List<String> errors = new ArrayList<>();
        if (email == null || email.isBlank()) {
            errors.add("El campo correo_electronico es obligatorio");
        }
        if (password == null || password.isBlank()) {
            errors.add("El campo clave es obligatorio");
        }
        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }
        return normalizeEmail(email);
    }

    private static String normalizeEmail(String email) {
        return email == null ? null : email.trim().toLowerCase(Locale.ROOT);
    }
}
