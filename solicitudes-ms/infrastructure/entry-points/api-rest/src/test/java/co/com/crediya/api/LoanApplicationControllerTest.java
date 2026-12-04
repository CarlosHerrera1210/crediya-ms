package co.com.crediya.api;

import co.com.crediya.model.exceptions.ClientNotFoundException;
import co.com.crediya.model.exceptions.ExternalServiceException;
import co.com.crediya.model.exceptions.ForbiddenOperationException;
import co.com.crediya.model.exceptions.ValidationException;
import co.com.crediya.model.loanapplication.LoanApplication;
import co.com.crediya.model.loantype.LoanType;
import co.com.crediya.model.status.Status;
import co.com.crediya.usecase.loanapplication.LoanApplicationUseCase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.client.RestTestClient;
import org.springframework.web.context.WebApplicationContext;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;

@SpringBootTest(classes = TestConfig.class, properties = {TestConfig.SECRET_PROPERTY, TestConfig.ISSUER_PROPERTY})
class LoanApplicationControllerTest {

    private static final String URI = "/api/v1/solicitud";
    private static final String BEARER = "Bearer ";
    private static final String CLIENT_DOCUMENT = "1020304050";
    private static final String CLIENT_TOKEN = TestTokens.token("CLIENTE", CLIENT_DOCUMENT);
    private static final String VALID_BODY = """
            {
              "documento_identidad": "1020304050",
              "monto": 5000000,
              "plazo": 24,
              "id_tipo_prestamo": 1
            }
            """;

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private LoanApplicationUseCase useCase;

    private RestTestClient client;

    @BeforeEach
    void setup() {
        Mockito.reset(useCase);
        client = RestTestClient.bindToApplicationContext(context)
                .configureServer(server -> server.apply(springSecurity()))
                .build();
    }

    @Test
    void shouldCreateLoanApplication() {
        when(useCase.registerLoanApplication(any(LoanApplication.class), any())).thenAnswer(inv ->
                inv.<LoanApplication>getArgument(0).toBuilder()
                        .id(10L)
                        .loanType(LoanType.builder().id(1).name("LIBRE_INVERSION").build())
                        .status(Status.builder().id(1).name(Status.PENDING_REVIEW).build())
                        .createdAt(LocalDateTime.of(2026, 12, 3, 10, 30))
                        .build());

        client.post().uri(URI)
                .contentType(MediaType.APPLICATION_JSON)
                .header(HttpHeaders.AUTHORIZATION, BEARER + CLIENT_TOKEN)
                .body(VALID_BODY)
                .exchange()
                .expectStatus().isCreated()
                .expectBody()
                .jsonPath("$.id_solicitud").isEqualTo(10)
                .jsonPath("$.documento_identidad").isEqualTo("1020304050")
                .jsonPath("$.monto").isEqualTo(5000000)
                .jsonPath("$.plazo").isEqualTo(24)
                .jsonPath("$.id_tipo_prestamo").isEqualTo(1)
                .jsonPath("$.tipo_prestamo").isEqualTo("LIBRE_INVERSION")
                .jsonPath("$.estado").isEqualTo("Pendiente de revisión")
                .jsonPath("$.fecha_creacion").isEqualTo("2026-12-03T10:30:00");

        Mockito.verify(useCase).registerLoanApplication(Mockito.argThat(a ->
                "1020304050".equals(a.getDocumentNumber())
                        && new BigDecimal("5000000").compareTo(a.getAmount()) == 0
                        && a.getTermMonths() == 24
                        && a.getLoanType().getId() == 1), Mockito.eq(CLIENT_DOCUMENT));
    }

    @Test
    void shouldReturnBadRequestOnValidationError() {
        when(useCase.registerLoanApplication(any(LoanApplication.class), any())).thenThrow(new ValidationException(
                List.of("El campo id_tipo_prestamo no corresponde a un tipo de préstamo existente")));

        client.post().uri(URI)
                .contentType(MediaType.APPLICATION_JSON)
                .header(HttpHeaders.AUTHORIZATION, BEARER + CLIENT_TOKEN)
                .body(VALID_BODY)
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.code").isEqualTo("VALIDATION_ERROR")
                .jsonPath("$.errors[0]").isEqualTo(
                        "El campo id_tipo_prestamo no corresponde a un tipo de préstamo existente");
    }

    @Test
    void shouldReturnNotFoundWhenClientDoesNotExist() {
        when(useCase.registerLoanApplication(any(LoanApplication.class), any()))
                .thenThrow(new ClientNotFoundException("1020304050"));

        client.post().uri(URI)
                .contentType(MediaType.APPLICATION_JSON)
                .header(HttpHeaders.AUTHORIZATION, BEARER + CLIENT_TOKEN)
                .body(VALID_BODY)
                .exchange()
                .expectStatus().isNotFound()
                .expectBody()
                .jsonPath("$.code").isEqualTo("CLIENT_NOT_FOUND");
    }

    @Test
    void shouldReturnServiceUnavailableWhenAuthenticationIsDown() {
        when(useCase.registerLoanApplication(any(LoanApplication.class), any()))
                .thenThrow(new ExternalServiceException("crediya-autenticacion-ms", "down", null));

        client.post().uri(URI)
                .contentType(MediaType.APPLICATION_JSON)
                .header(HttpHeaders.AUTHORIZATION, BEARER + CLIENT_TOKEN)
                .body(VALID_BODY)
                .exchange()
                .expectStatus().isEqualTo(503)
                .expectBody()
                .jsonPath("$.code").isEqualTo("EXTERNAL_SERVICE_UNAVAILABLE");
    }

    @Test
    void shouldReturnBadRequestWhenAmountIsNotNumeric() {
        client.post().uri(URI)
                .contentType(MediaType.APPLICATION_JSON)
                .header(HttpHeaders.AUTHORIZATION, BEARER + CLIENT_TOKEN)
                .body(VALID_BODY.replace("5000000", "\"mucho\""))
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.code").isEqualTo("INVALID_REQUEST_BODY");
    }

    @Test
    void shouldReturnBadRequestWhenTermIsNotInteger() {
        client.post().uri(URI)
                .contentType(MediaType.APPLICATION_JSON)
                .header(HttpHeaders.AUTHORIZATION, BEARER + CLIENT_TOKEN)
                .body(VALID_BODY.replace("24", "\"dos anios\""))
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.code").isEqualTo("INVALID_REQUEST_BODY");
    }

    @Test
    void shouldHideUnexpectedErrors() {
        when(useCase.registerLoanApplication(any(LoanApplication.class), any()))
                .thenThrow(new IllegalStateException("db password=secret"));

        client.post().uri(URI)
                .contentType(MediaType.APPLICATION_JSON)
                .header(HttpHeaders.AUTHORIZATION, BEARER + CLIENT_TOKEN)
                .body(VALID_BODY)
                .exchange()
                .expectStatus().is5xxServerError()
                .expectBody()
                .jsonPath("$.code").isEqualTo("INTERNAL_ERROR")
                .jsonPath("$.message").isEqualTo("Ocurrió un error inesperado, por favor intente más tarde");
    }

    @Test
    void shouldReturnMethodNotAllowedWithControlledBody() {
        client.get().uri(URI)
                .header(HttpHeaders.AUTHORIZATION, BEARER + CLIENT_TOKEN)
                .exchange()
                .expectStatus().isEqualTo(405)
                .expectBody()
                .jsonPath("$.code").isEqualTo("REQUEST_ERROR");
    }

    private RestTestClient.ResponseSpec postWithToken(String token) {
        RestTestClient.RequestBodySpec request = client.post().uri(URI).contentType(MediaType.APPLICATION_JSON);
        if (token != null) {
            request.header(HttpHeaders.AUTHORIZATION, BEARER + token);
        }
        return request.body(VALID_BODY).exchange();
    }

    @Test
    void shouldRequireAuthentication() {
        postWithToken(null)
                .expectStatus().isUnauthorized()
                .expectBody()
                .jsonPath("$.code").isEqualTo("UNAUTHORIZED")
                .jsonPath("$.message").isEqualTo("Debe iniciar sesión para acceder a este recurso");
        Mockito.verifyNoInteractions(useCase);
    }

    @Test
    void shouldRejectTokenSignedWithAnotherSecret() {
        String forged = TestTokens.token("CLIENTE", CLIENT_DOCUMENT, "otro-secreto-de-al-menos-32-bytes-0000",
                TestConfig.ISSUER, Instant.now().plusSeconds(3600));

        postWithToken(forged)
                .expectStatus().isUnauthorized()
                .expectBody()
                .jsonPath("$.code").isEqualTo("UNAUTHORIZED")
                .jsonPath("$.message").isEqualTo(
                        "El token de acceso es inválido o ha expirado, inicie sesión nuevamente");
        Mockito.verifyNoInteractions(useCase);
    }

    @Test
    void shouldRejectExpiredToken() {
        String expired = TestTokens.token("CLIENTE", CLIENT_DOCUMENT, TestConfig.SECRET, TestConfig.ISSUER,
                Instant.now().minusSeconds(3600));

        postWithToken(expired).expectStatus().isUnauthorized();
        Mockito.verifyNoInteractions(useCase);
    }

    @Test
    void shouldRejectTokenFromAnotherIssuer() {
        String foreign = TestTokens.token("CLIENTE", CLIENT_DOCUMENT, TestConfig.SECRET, "otro-emisor",
                Instant.now().plusSeconds(3600));

        postWithToken(foreign).expectStatus().isUnauthorized();
        Mockito.verifyNoInteractions(useCase);
    }

    @Test
    void shouldForbidAdminsFromCreatingApplications() {
        postWithToken(TestTokens.token("ADMIN", null))
                .expectStatus().isForbidden()
                .expectBody()
                .jsonPath("$.code").isEqualTo("FORBIDDEN")
                .jsonPath("$.message").isEqualTo("No tiene permisos para realizar esta acción con su rol");
        Mockito.verifyNoInteractions(useCase);
    }

    @Test
    void shouldForbidAdvisorsFromCreatingApplications() {
        postWithToken(TestTokens.token("ASESOR", "5555555555")).expectStatus().isForbidden();
        Mockito.verifyNoInteractions(useCase);
    }

    @Test
    void shouldForbidClientsCreatingApplicationsForSomeoneElse() {
        when(useCase.registerLoanApplication(any(LoanApplication.class), any()))
                .thenThrow(new ForbiddenOperationException("Solo puedes crear solicitudes de préstamo a tu nombre"));

        postWithToken(TestTokens.token("CLIENTE", "9999999999"))
                .expectStatus().isForbidden()
                .expectBody()
                .jsonPath("$.code").isEqualTo("FORBIDDEN")
                .jsonPath("$.message").isEqualTo("Solo puedes crear solicitudes de préstamo a tu nombre");
        Mockito.verify(useCase).registerLoanApplication(any(LoanApplication.class), Mockito.eq("9999999999"));
    }

    @Test
    void shouldKeepProjectReferrerPolicy() {
        postWithToken(null)
                .expectHeader().valueEquals("Referrer-Policy", "strict-origin-when-cross-origin");
    }
}
