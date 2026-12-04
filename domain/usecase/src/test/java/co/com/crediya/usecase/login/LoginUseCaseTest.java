package co.com.crediya.usecase.login;

import co.com.crediya.model.auth.AuthToken;
import co.com.crediya.model.auth.gateways.PasswordEncoderGateway;
import co.com.crediya.model.auth.gateways.TokenGateway;
import co.com.crediya.model.exceptions.InvalidCredentialsException;
import co.com.crediya.model.exceptions.ValidationException;
import co.com.crediya.model.role.Role;
import co.com.crediya.model.role.gateways.RoleRepository;
import co.com.crediya.model.user.User;
import co.com.crediya.model.user.gateways.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class LoginUseCaseTest {

    private static final Role ADVISOR = Role.builder().id(2).name(Role.ADVISOR).build();
    private static final User STORED = User.builder()
            .id(5L).email("asesor@crediya.com").roleId(2).password("$hash").build();

    private UserRepository userRepository;
    private RoleRepository roleRepository;
    private PasswordEncoderGateway passwordEncoder;
    private TokenGateway tokenGateway;
    private LoginUseCase loginUseCase;

    @BeforeEach
    void setUp() {
        userRepository = mock(UserRepository.class);
        roleRepository = mock(RoleRepository.class);
        passwordEncoder = mock(PasswordEncoderGateway.class);
        tokenGateway = mock(TokenGateway.class);
        loginUseCase = new LoginUseCase(userRepository, roleRepository, passwordEncoder, tokenGateway);

        when(userRepository.findByEmail("asesor@crediya.com")).thenReturn(Mono.just(STORED));
        when(userRepository.findByEmail("nadie@crediya.com")).thenReturn(Mono.empty());
        when(roleRepository.findById(2)).thenReturn(Mono.just(ADVISOR));
        when(passwordEncoder.matches("Correcta123", "$hash")).thenReturn(true);
        when(passwordEncoder.matches("Incorrecta", "$hash")).thenReturn(false);
        when(tokenGateway.generate(any(User.class), any(Role.class))).thenReturn(new AuthToken("jwt-token", 3600));
    }

    @Test
    void shouldIssueTokenWithRoleForValidCredentials() {
        StepVerifier.create(loginUseCase.login("  Asesor@Crediya.com ", "Correcta123"))
                .assertNext(result -> {
                    assertEquals("jwt-token", result.getToken().getToken());
                    assertEquals(3600, result.getToken().getExpiresInSeconds());
                    assertEquals("asesor@crediya.com", result.getEmail());
                    assertEquals(Role.ADVISOR, result.getRoleName());
                })
                .verifyComplete();
        verify(tokenGateway).generate(STORED, ADVISOR);
    }

    @Test
    void shouldRejectWrongPassword() {
        StepVerifier.create(loginUseCase.login("asesor@crediya.com", "Incorrecta"))
                .expectError(InvalidCredentialsException.class)
                .verify();
        verify(tokenGateway, never()).generate(any(), any());
    }

    @Test
    void shouldRejectUnknownEmailWithTheSameError() {
        StepVerifier.create(loginUseCase.login("nadie@crediya.com", "Correcta123"))
                .expectErrorSatisfies(error -> assertEquals("Correo electrónico o clave incorrectos",
                        assertInstanceOf(InvalidCredentialsException.class, error).getMessage()))
                .verify();
        verify(passwordEncoder, never()).matches(anyString(), anyString());
    }

    @Test
    void shouldRejectUserWithoutPassword() {
        when(userRepository.findByEmail("viejo@crediya.com"))
                .thenReturn(Mono.just(STORED.toBuilder().email("viejo@crediya.com").password(null).build()));

        StepVerifier.create(loginUseCase.login("viejo@crediya.com", "Correcta123"))
                .expectError(InvalidCredentialsException.class)
                .verify();
    }

    @Test
    void shouldAllowUnlimitedAttempts() {
        for (int i = 0; i < 10; i++) {
            StepVerifier.create(loginUseCase.login("asesor@crediya.com", "Incorrecta"))
                    .expectError(InvalidCredentialsException.class)
                    .verify();
        }

        StepVerifier.create(loginUseCase.login("asesor@crediya.com", "Correcta123"))
                .expectNextCount(1)
                .verifyComplete();
        verify(passwordEncoder, times(10)).matches("Incorrecta", "$hash");
    }

    @Test
    void shouldRequireEmailAndPassword() {
        StepVerifier.create(loginUseCase.login(" ", null))
                .expectErrorSatisfies(error -> {
                    ValidationException ex = assertInstanceOf(ValidationException.class, error);
                    assertEquals(2, ex.getErrors().size());
                })
                .verify();
        verify(userRepository, never()).findByEmail(anyString());
    }

    @Test
    void shouldFailWhenUserRoleDoesNotExist() {
        when(roleRepository.findById(2)).thenReturn(Mono.empty());

        StepVerifier.create(loginUseCase.login("asesor@crediya.com", "Correcta123"))
                .expectError(IllegalStateException.class)
                .verify();
    }
}
