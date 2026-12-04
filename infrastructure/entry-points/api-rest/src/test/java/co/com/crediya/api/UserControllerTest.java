package co.com.crediya.api;

import co.com.crediya.model.auth.AuthenticatedUser;
import co.com.crediya.model.exceptions.DocumentAlreadyRegisteredException;
import co.com.crediya.model.exceptions.EmailAlreadyRegisteredException;
import co.com.crediya.model.exceptions.ForbiddenOperationException;
import co.com.crediya.model.exceptions.UserNotFoundException;
import co.com.crediya.model.exceptions.ValidationException;
import co.com.crediya.model.user.User;
import co.com.crediya.usecase.user.UserUseCase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.test.web.reactive.server.SecurityMockServerConfigurers;
import org.springframework.security.test.web.reactive.server.SecurityMockServerConfigurers.JwtMutator;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.reactive.server.SecurityMockServerConfigurers.springSecurity;

@SpringBootTest(classes = TestConfig.class, properties = {TestConfig.SECRET_PROPERTY, TestConfig.ISSUER_PROPERTY})
class UserControllerTest {

    private static final String URI = "/api/v1/usuarios";
    private static final String VALID_BODY = """
            {
              "nombres": "Ana",
              "apellidos": "Perez",
              "fecha_nacimiento": "1990-05-20",
              "direccion": "Calle 1",
              "telefono": "3001234567",
              "correo_electronico": "ana@mail.com",
              "salario_base": 2500000,
              "documento_identidad": "1020304050",
              "id_rol": 3,
              "clave": "Secreta123"
            }
            """;

    @Autowired
    private ApplicationContext context;

    @Autowired
    private UserUseCase userUseCase;

    private WebTestClient client;

    @BeforeEach
    void setup() {
        Mockito.reset(userUseCase);
        client = WebTestClient.bindToApplicationContext(context)
                .apply(springSecurity())
                .configureClient()
                .build();
    }

    static JwtMutator as(String role, String document) {
        return SecurityMockServerConfigurers.mockJwt()
                .jwt(jwt -> {
                    jwt.subject(role.toLowerCase() + "@crediya.com").claim("role", role);
                    if (document != null) {
                        jwt.claim("documento", document);
                    }
                })
                .authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }

    private static User storedUser(Long id, String names, String email) {
        return User.builder()
                .id(id).names(names).lastNames("Perez")
                .birthDate(LocalDate.of(1990, 5, 20))
                .email(email)
                .baseSalary(new BigDecimal("2500000"))
                .documentNumber("1020304050")
                .roleId(3)
                .password("$2a$10$hash")
                .build();
    }

    private WebTestClient.ResponseSpec postUser(JwtMutator caller, String body) {
        return client.mutateWith(caller).post().uri(URI)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(body)
                .exchange();
    }

    @Test
    void shouldCreateUserAsAdminWithoutExposingPassword() {
        when(userUseCase.registerUser(any(User.class))).thenAnswer(inv ->
                Mono.just(inv.<User>getArgument(0).toBuilder().id(1L).password("$2a$10$hash").build()));

        postUser(as("ADMIN", null), VALID_BODY)
                .expectStatus().isCreated()
                .expectBody()
                .jsonPath("$.id").isEqualTo(1)
                .jsonPath("$.nombres").isEqualTo("Ana")
                .jsonPath("$.fecha_nacimiento").isEqualTo("1990-05-20")
                .jsonPath("$.documento_identidad").isEqualTo("1020304050")
                .jsonPath("$.id_rol").isEqualTo(3)
                .jsonPath("$.clave").doesNotExist();

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userUseCase).registerUser(captor.capture());
        assertEquals("Secreta123", captor.getValue().getPassword());
        assertEquals(0, new BigDecimal("2500000").compareTo(captor.getValue().getBaseSalary()));
    }

    @Test
    void shouldCreateUserAsAdvisor() {
        when(userUseCase.registerUser(any(User.class))).thenAnswer(inv ->
                Mono.just(inv.<User>getArgument(0).toBuilder().id(2L).build()));

        postUser(as("ASESOR", null), VALID_BODY).expectStatus().isCreated();
    }

    @Test
    void shouldForbidClientFromCreatingUsers() {
        postUser(as("CLIENTE", "1020304050"), VALID_BODY)
                .expectStatus().isForbidden()
                .expectBody()
                .jsonPath("$.code").isEqualTo("FORBIDDEN")
                .jsonPath("$.path").isEqualTo(URI);
        verify(userUseCase, never()).registerUser(any());
    }

    @Test
    void shouldRequireAuthenticationToCreateUsers() {
        client.post().uri(URI)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(VALID_BODY)
                .exchange()
                .expectStatus().isUnauthorized()
                .expectBody()
                .jsonPath("$.code").isEqualTo("UNAUTHORIZED")
                .jsonPath("$.message").isEqualTo("Debe iniciar sesión para acceder a este recurso");
        verify(userUseCase, never()).registerUser(any());
    }

    @Test
    void shouldRejectInvalidToken() {
        client.post().uri(URI)
                .header(HttpHeaders.AUTHORIZATION, "Bearer token-falso")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(VALID_BODY)
                .exchange()
                .expectStatus().isUnauthorized()
                .expectBody()
                .jsonPath("$.code").isEqualTo("UNAUTHORIZED")
                .jsonPath("$.message").isEqualTo(
                        "El token de acceso es inválido o ha expirado, inicie sesión nuevamente");
    }

    @Test
    void shouldReturnBadRequestOnValidationError() {
        when(userUseCase.registerUser(any(User.class)))
                .thenReturn(Mono.error(new ValidationException(List.of("El campo clave es obligatorio"))));

        postUser(as("ADMIN", null), VALID_BODY)
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.code").isEqualTo("VALIDATION_ERROR")
                .jsonPath("$.errors[0]").isEqualTo("El campo clave es obligatorio");
    }

    @Test
    void shouldReturnConflictWhenEmailExists() {
        when(userUseCase.registerUser(any(User.class)))
                .thenReturn(Mono.error(new EmailAlreadyRegisteredException("ana@mail.com")));

        postUser(as("ADMIN", null), VALID_BODY)
                .expectStatus().isEqualTo(409)
                .expectBody().jsonPath("$.code").isEqualTo("EMAIL_ALREADY_REGISTERED");
    }

    @Test
    void shouldReturnConflictWhenDocumentExists() {
        when(userUseCase.registerUser(any(User.class)))
                .thenReturn(Mono.error(new DocumentAlreadyRegisteredException("1020304050")));

        postUser(as("ADMIN", null), VALID_BODY)
                .expectStatus().isEqualTo(409)
                .expectBody().jsonPath("$.code").isEqualTo("DOCUMENT_ALREADY_REGISTERED");
    }

    @Test
    void shouldReturnBadRequestWhenSalaryIsNotNumeric() {
        postUser(as("ADMIN", null), VALID_BODY.replace("2500000", "\"mucho\""))
                .expectStatus().isBadRequest()
                .expectBody().jsonPath("$.code").isEqualTo("INVALID_REQUEST_BODY");
    }

    @Test
    void shouldReturnBadRequestOnMalformedJson() {
        postUser(as("ADMIN", null), "{ esto no es json")
                .expectStatus().isBadRequest()
                .expectBody().jsonPath("$.code").isEqualTo("INVALID_REQUEST_BODY");
    }

    @Test
    void shouldHideUnexpectedErrors() {
        when(userUseCase.registerUser(any(User.class)))
                .thenReturn(Mono.error(new IllegalStateException("db password=secret")));

        postUser(as("ADMIN", null), VALID_BODY)
                .expectStatus().is5xxServerError()
                .expectBody()
                .jsonPath("$.code").isEqualTo("INTERNAL_ERROR")
                .jsonPath("$.message").isEqualTo("Ocurrió un error inesperado, por favor intente más tarde");
    }

    @Test
    void shouldReturnUnsupportedMediaTypeWithControlledBody() {
        client.mutateWith(as("ADMIN", null)).post().uri(URI)
                .contentType(MediaType.TEXT_PLAIN)
                .bodyValue("hola")
                .exchange()
                .expectStatus().isEqualTo(415)
                .expectBody().jsonPath("$.code").isEqualTo("REQUEST_ERROR");
    }

    @Test
    void shouldReturnMethodNotAllowedWithControlledBody() {
        client.mutateWith(as("ADMIN", null)).delete().uri(URI)
                .exchange()
                .expectStatus().isEqualTo(405)
                .expectBody().jsonPath("$.code").isEqualTo("REQUEST_ERROR");
    }

    @Test
    void shouldListAllUsersForAdvisor() {
        when(userUseCase.listUsers()).thenReturn(Flux.just(
                storedUser(1L, "Ana", "ana@mail.com"), storedUser(2L, "Luis", "luis@mail.com")));

        client.mutateWith(as("ASESOR", null)).get().uri(URI)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.length()").isEqualTo(2)
                .jsonPath("$[1].correo_electronico").isEqualTo("luis@mail.com")
                .jsonPath("$[0].clave").doesNotExist();
    }

    @Test
    void shouldForbidClientFromListingUsers() {
        client.mutateWith(as("CLIENTE", "1020304050")).get().uri(URI)
                .exchange()
                .expectStatus().isForbidden();
        verify(userUseCase, never()).listUsers();
    }

    @Test
    void shouldGetUserById() {
        when(userUseCase.getUserById(1L)).thenReturn(Mono.just(storedUser(1L, "Ana", "ana@mail.com")));

        client.mutateWith(as("ADMIN", null)).get().uri(URI + "/1")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.id").isEqualTo(1)
                .jsonPath("$.salario_base").isEqualTo(2500000);
    }

    @Test
    void shouldReturnNotFoundWhenUserDoesNotExist() {
        when(userUseCase.getUserById(999L)).thenReturn(Mono.error(new UserNotFoundException(999L)));

        client.mutateWith(as("ADMIN", null)).get().uri(URI + "/999")
                .exchange()
                .expectStatus().isNotFound()
                .expectBody()
                .jsonPath("$.code").isEqualTo("USER_NOT_FOUND")
                .jsonPath("$.path").isEqualTo(URI + "/999");
    }

    @Test
    void shouldReturnBadRequestWhenIdIsNotNumeric() {
        client.mutateWith(as("ADMIN", null)).get().uri(URI + "/abc")
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.code").isEqualTo("INVALID_PARAMETER")
                .jsonPath("$.message").isEqualTo("El parámetro id tiene un formato inválido");
    }

    @Test
    void shouldLetClientGetItsOwnDocument() {
        when(userUseCase.getUserByDocumentNumber(eq("1020304050"), any(AuthenticatedUser.class)))
                .thenReturn(Mono.just(storedUser(1L, "Ana", "ana@mail.com")));

        client.mutateWith(as("CLIENTE", "1020304050")).get().uri(URI + "/documento/1020304050")
                .exchange()
                .expectStatus().isOk()
                .expectBody().jsonPath("$.id").isEqualTo(1);

        ArgumentCaptor<AuthenticatedUser> captor = ArgumentCaptor.forClass(AuthenticatedUser.class);
        verify(userUseCase).getUserByDocumentNumber(eq("1020304050"), captor.capture());
        assertEquals("CLIENTE", captor.getValue().getRoleName());
        assertEquals("1020304050", captor.getValue().getDocumentNumber());
    }

    @Test
    void shouldReturnForbiddenWhenClientQueriesAnotherDocument() {
        when(userUseCase.getUserByDocumentNumber(eq("999"), any(AuthenticatedUser.class)))
                .thenReturn(Mono.error(new ForbiddenOperationException(
                        "Un cliente solo puede consultar su propia información")));

        client.mutateWith(as("CLIENTE", "1020304050")).get().uri(URI + "/documento/999")
                .exchange()
                .expectStatus().isForbidden()
                .expectBody()
                .jsonPath("$.code").isEqualTo("FORBIDDEN")
                .jsonPath("$.message").isEqualTo("Un cliente solo puede consultar su propia información");
    }

    @Test
    void shouldReturnNotFoundWhenDocumentIsNotRegistered() {
        when(userUseCase.getUserByDocumentNumber(eq("999"), any(AuthenticatedUser.class)))
                .thenReturn(Mono.error(UserNotFoundException.byDocumentNumber("999")));

        client.mutateWith(as("ASESOR", null)).get().uri(URI + "/documento/999")
                .exchange()
                .expectStatus().isNotFound()
                .expectBody().jsonPath("$.code").isEqualTo("USER_NOT_FOUND");
    }

    @Test
    void shouldAddSecurityHeaders() {
        when(userUseCase.listUsers()).thenReturn(Flux.empty());

        client.mutateWith(as("ADMIN", null)).get().uri(URI)
                .exchange()
                .expectStatus().isOk()
                .expectHeader().valueEquals("X-Content-Type-Options", "nosniff")
                .expectHeader().valueEquals("Referrer-Policy", "strict-origin-when-cross-origin");
    }
}
