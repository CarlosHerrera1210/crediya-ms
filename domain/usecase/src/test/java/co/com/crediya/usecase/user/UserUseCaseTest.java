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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class UserUseCaseTest {

    private static final int CLIENT_ROLE_ID = 3;

    private UserRepository userRepository;
    private RoleRepository roleRepository;
    private PasswordEncoderGateway passwordEncoder;
    private UserUseCase userUseCase;

    @BeforeEach
    void setUp() {
        userRepository = mock(UserRepository.class);
        roleRepository = mock(RoleRepository.class);
        passwordEncoder = mock(PasswordEncoderGateway.class);
        userUseCase = new UserUseCase(userRepository, roleRepository, passwordEncoder);

        when(userRepository.existsByEmail(anyString())).thenReturn(Mono.just(false));
        when(userRepository.existsByDocumentNumber(anyString())).thenReturn(Mono.just(false));
        when(userRepository.save(any(User.class)))
                .thenAnswer(inv -> Mono.just(inv.<User>getArgument(0).toBuilder().id(100L).build()));
        when(roleRepository.findByName(Role.DEFAULT_ROLE_NAME))
                .thenReturn(Mono.just(Role.builder().id(CLIENT_ROLE_ID).name(Role.DEFAULT_ROLE_NAME).build()));
        when(passwordEncoder.encode(anyString())).thenAnswer(inv -> "hashed:" + inv.getArgument(0));
    }

    private static User validUser() {
        return User.builder()
                .names("Ana Maria")
                .lastNames("Perez Gomez")
                .birthDate(LocalDate.of(1990, 5, 20))
                .address("Calle 1 # 2-3")
                .phone("3001234567")
                .email("ana.perez@mail.com")
                .baseSalary(new BigDecimal("2500000"))
                .documentNumber("1020304050")
                .password("Secreta123")
                .build();
    }

    private User savedUser() {
        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        return captor.getValue();
    }

    private static void expectValidationError(Mono<?> result, String expectedFirstError) {
        StepVerifier.create(result)
                .expectErrorSatisfies(error -> {
                    ValidationException ex = assertInstanceOf(ValidationException.class, error);
                    assertEquals(expectedFirstError, ex.getErrors().getFirst());
                })
                .verify();
    }

    @Test
    void shouldRegisterValidUserWithHashedPassword() {
        StepVerifier.create(userUseCase.registerUser(validUser()))
                .assertNext(result -> {
                    assertEquals(100L, result.getId());
                    assertEquals("ana.perez@mail.com", result.getEmail());
                })
                .verifyComplete();

        assertEquals("hashed:Secreta123", savedUser().getPassword());
    }

    @Test
    void shouldNormalizeDataAndIgnoreClientId() {
        User input = validUser().toBuilder()
                .id(999L)
                .names("  Ana  ")
                .email("  Ana.Perez@MAIL.com ")
                .build();

        StepVerifier.create(userUseCase.registerUser(input)).expectNextCount(1).verifyComplete();

        verify(userRepository).existsByEmail("ana.perez@mail.com");
        User saved = savedUser();
        assertNull(saved.getId());
        assertEquals("Ana", saved.getNames());
        assertEquals("ana.perez@mail.com", saved.getEmail());
    }

    @Test
    void shouldRejectWhenEmailAlreadyRegistered() {
        when(userRepository.existsByEmail("ana.perez@mail.com")).thenReturn(Mono.just(true));

        StepVerifier.create(userUseCase.registerUser(validUser()))
                .expectError(EmailAlreadyRegisteredException.class)
                .verify();
        verify(userRepository, never()).save(any());
    }

    @Test
    void shouldReportAllMissingRequiredFields() {
        User input = User.builder().names(" ").lastNames(null).email("").baseSalary(null).password(null).build();

        StepVerifier.create(userUseCase.registerUser(input))
                .expectErrorSatisfies(error -> {
                    ValidationException ex = assertInstanceOf(ValidationException.class, error);
                    assertEquals(5, ex.getErrors().size());
                    assertTrue(ex.getErrors().contains("El campo nombres es obligatorio"));
                    assertTrue(ex.getErrors().contains("El campo apellidos es obligatorio"));
                    assertTrue(ex.getErrors().contains("El campo correo_electronico es obligatorio"));
                    assertTrue(ex.getErrors().contains("El campo salario_base es obligatorio"));
                    assertTrue(ex.getErrors().contains("El campo clave es obligatorio"));
                })
                .verify();
        verify(userRepository, never()).existsByEmail(anyString());
        verify(userRepository, never()).save(any());
    }

    @ParameterizedTest
    @ValueSource(strings = {"correo", "correo@", "@mail.com", "a@b", "a b@mail.com", "a@mail.c"})
    void shouldRejectInvalidEmailFormat(String email) {
        expectValidationError(userUseCase.registerUser(validUser().toBuilder().email(email).build()),
                "El campo correo_electronico no tiene un formato válido");
    }

    @ParameterizedTest
    @ValueSource(strings = {"-0.01", "15000000.01", "20000000"})
    void shouldRejectSalaryOutOfRange(String salary) {
        expectValidationError(userUseCase.registerUser(validUser().toBuilder().baseSalary(new BigDecimal(salary)).build()),
                "El campo salario_base debe estar entre 0 y 15000000");
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "15000000", "15000000.00"})
    void shouldAcceptSalaryAtRangeLimits(String salary) {
        StepVerifier.create(userUseCase.registerUser(validUser().toBuilder().baseSalary(new BigDecimal(salary)).build()))
                .assertNext(result -> assertEquals(0, new BigDecimal(salary).compareTo(result.getBaseSalary())))
                .verifyComplete();
    }

    @ParameterizedTest
    @ValueSource(strings = {"corta", "1234567"})
    void shouldRejectShortPassword(String password) {
        expectValidationError(userUseCase.registerUser(validUser().toBuilder().password(password).build()),
                "El campo clave debe tener entre 8 y 72 caracteres");
    }

    @Test
    void shouldRejectPasswordLongerThanBcryptLimit() {
        expectValidationError(userUseCase.registerUser(validUser().toBuilder().password("a".repeat(73)).build()),
                "El campo clave debe tener entre 8 y 72 caracteres");
    }

    @Test
    void shouldAssignDefaultRoleWhenNoneIsRequested() {
        StepVerifier.create(userUseCase.registerUser(validUser()))
                .assertNext(result -> assertEquals(CLIENT_ROLE_ID, result.getRoleId()))
                .verifyComplete();
        verify(roleRepository, never()).existsById(any());
    }

    @Test
    void shouldKeepRequestedRoleWhenItExists() {
        when(roleRepository.existsById(1)).thenReturn(Mono.just(true));

        StepVerifier.create(userUseCase.registerUser(validUser().toBuilder().roleId(1).build()))
                .assertNext(result -> assertEquals(1, result.getRoleId()))
                .verifyComplete();
        verify(roleRepository, never()).findByName(anyString());
    }

    @Test
    void shouldRejectRequestedRoleThatDoesNotExist() {
        when(roleRepository.existsById(99)).thenReturn(Mono.just(false));

        expectValidationError(userUseCase.registerUser(validUser().toBuilder().roleId(99).build()),
                "El campo id_rol no corresponde a un rol existente");
        verify(userRepository, never()).save(any());
    }

    @Test
    void shouldFailWhenDefaultRoleIsMissingInDatabase() {
        when(roleRepository.findByName(Role.DEFAULT_ROLE_NAME)).thenReturn(Mono.empty());

        StepVerifier.create(userUseCase.registerUser(validUser()))
                .expectError(IllegalStateException.class)
                .verify();
        verify(userRepository, never()).save(any());
    }

    @Test
    void shouldRejectWhenDocumentAlreadyRegistered() {
        when(userRepository.existsByDocumentNumber("1020304050")).thenReturn(Mono.just(true));

        StepVerifier.create(userUseCase.registerUser(validUser()))
                .expectErrorSatisfies(error -> assertEquals(DocumentAlreadyRegisteredException.CODE,
                        assertInstanceOf(DocumentAlreadyRegisteredException.class, error).getCode()))
                .verify();
        verify(userRepository, never()).save(any());
    }

    @Test
    void shouldTrimDocumentNumber() {
        StepVerifier.create(userUseCase.registerUser(validUser().toBuilder().documentNumber("  1020304050 ").build()))
                .expectNextCount(1)
                .verifyComplete();

        verify(userRepository).existsByDocumentNumber("1020304050");
        assertEquals("1020304050", savedUser().getDocumentNumber());
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "   "})
    void shouldRegisterWithoutDocumentNumber(String documentNumber) {
        StepVerifier.create(userUseCase.registerUser(validUser().toBuilder().documentNumber(documentNumber).build()))
                .expectNextCount(1)
                .verifyComplete();

        assertNull(savedUser().getDocumentNumber());
        verify(userRepository, never()).existsByDocumentNumber(any());
    }

    @Test
    void shouldRejectDocumentLongerThanLimit() {
        expectValidationError(userUseCase.registerUser(validUser().toBuilder().documentNumber("1".repeat(21)).build()),
                "El campo documento_identidad no puede tener más de 20 caracteres");
    }

    @Test
    void shouldAllowOptionalFieldsToBeNull() {
        User input = validUser().toBuilder().birthDate(null).address(null).phone(null).build();

        StepVerifier.create(userUseCase.registerUser(input))
                .assertNext(result -> assertEquals(100L, result.getId()))
                .verifyComplete();
    }

    @Test
    void shouldListAllUsers() {
        when(userRepository.findAll()).thenReturn(Flux.just(validUser(), validUser()));

        StepVerifier.create(userUseCase.listUsers()).expectNextCount(2).verifyComplete();
    }

    @Test
    void shouldReturnEmptyListWhenThereAreNoUsers() {
        when(userRepository.findAll()).thenReturn(Flux.empty());

        StepVerifier.create(userUseCase.listUsers()).verifyComplete();
    }

    @Test
    void shouldGetUserById() {
        User stored = validUser().toBuilder().id(1L).build();
        when(userRepository.findById(1L)).thenReturn(Mono.just(stored));

        StepVerifier.create(userUseCase.getUserById(1L)).expectNext(stored).verifyComplete();
    }

    @Test
    void shouldThrowNotFoundWhenUserDoesNotExist() {
        when(userRepository.findById(999L)).thenReturn(Mono.empty());

        StepVerifier.create(userUseCase.getUserById(999L))
                .expectErrorSatisfies(error -> assertEquals("No existe un usuario con id 999",
                        assertInstanceOf(UserNotFoundException.class, error).getMessage()))
                .verify();
    }

    private static AuthenticatedUser requester(String role, String document) {
        return AuthenticatedUser.builder().email("caller@mail.com").roleName(role).documentNumber(document).build();
    }

    @Test
    void shouldLetAdvisorGetAnyUserByDocumentNumber() {
        User stored = validUser().toBuilder().id(1L).build();
        when(userRepository.findByDocumentNumber("1020304050")).thenReturn(Mono.just(stored));

        StepVerifier.create(userUseCase.getUserByDocumentNumber(" 1020304050 ", requester(Role.ADVISOR, null)))
                .expectNext(stored)
                .verifyComplete();
    }

    @Test
    void shouldLetClientGetItsOwnDocument() {
        User stored = validUser().toBuilder().id(1L).build();
        when(userRepository.findByDocumentNumber("1020304050")).thenReturn(Mono.just(stored));

        StepVerifier.create(userUseCase.getUserByDocumentNumber("1020304050", requester(Role.CLIENT, "1020304050")))
                .expectNext(stored)
                .verifyComplete();
    }

    @Test
    void shouldForbidClientFromGettingAnotherDocument() {
        StepVerifier.create(userUseCase.getUserByDocumentNumber("1020304050", requester(Role.CLIENT, "555")))
                .expectError(ForbiddenOperationException.class)
                .verify();
        verify(userRepository, never()).findByDocumentNumber(anyString());
    }

    @Test
    void shouldThrowNotFoundWhenDocumentIsNotRegistered() {
        when(userRepository.findByDocumentNumber("999")).thenReturn(Mono.empty());

        StepVerifier.create(userUseCase.getUserByDocumentNumber("999", requester(Role.ADMIN, null)))
                .expectErrorSatisfies(error -> assertEquals("No existe un usuario con documento de identidad 999",
                        assertInstanceOf(UserNotFoundException.class, error).getMessage()))
                .verify();
    }
}
