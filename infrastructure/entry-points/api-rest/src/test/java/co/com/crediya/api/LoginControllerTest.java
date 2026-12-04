package co.com.crediya.api;

import co.com.crediya.model.auth.AuthToken;
import co.com.crediya.model.auth.LoginResult;
import co.com.crediya.model.exceptions.InvalidCredentialsException;
import co.com.crediya.model.exceptions.ValidationException;
import co.com.crediya.usecase.login.LoginUseCase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.http.MediaType;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Mono;

import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.reactive.server.SecurityMockServerConfigurers.springSecurity;

@SpringBootTest(classes = TestConfig.class, properties = {TestConfig.SECRET_PROPERTY, TestConfig.ISSUER_PROPERTY})
class LoginControllerTest {

    private static final String URI = "/api/v1/login";

    @Autowired
    private ApplicationContext context;

    @Autowired
    private LoginUseCase loginUseCase;

    private WebTestClient client;

    @BeforeEach
    void setup() {
        Mockito.reset(loginUseCase);
        client = WebTestClient.bindToApplicationContext(context)
                .apply(springSecurity())
                .configureClient()
                .build();
    }

    private WebTestClient.ResponseSpec login(String body) {
        return client.post().uri(URI)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(body)
                .exchange();
    }

    @Test
    void shouldReturnTokenWithoutRequiringAuthentication() {
        when(loginUseCase.login("asesor@crediya.com", "Correcta123")).thenReturn(Mono.just(LoginResult.builder()
                .token(new AuthToken("jwt-token", 3600))
                .email("asesor@crediya.com")
                .roleName("ASESOR")
                .build()));

        login("{\"correo_electronico\":\"asesor@crediya.com\",\"clave\":\"Correcta123\"}")
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.token").isEqualTo("jwt-token")
                .jsonPath("$.tipo_token").isEqualTo("Bearer")
                .jsonPath("$.expira_en_segundos").isEqualTo(3600)
                .jsonPath("$.correo_electronico").isEqualTo("asesor@crediya.com")
                .jsonPath("$.rol").isEqualTo("ASESOR");
    }

    @Test
    void shouldReturnUnauthorizedOnInvalidCredentials() {
        when(loginUseCase.login("asesor@crediya.com", "mala"))
                .thenReturn(Mono.error(new InvalidCredentialsException()));

        login("{\"correo_electronico\":\"asesor@crediya.com\",\"clave\":\"mala\"}")
                .expectStatus().isUnauthorized()
                .expectBody()
                .jsonPath("$.code").isEqualTo("INVALID_CREDENTIALS")
                .jsonPath("$.message").isEqualTo("Correo electrónico o clave incorrectos");
    }

    @Test
    void shouldReturnBadRequestWhenFieldsAreMissing() {
        when(loginUseCase.login(null, null)).thenReturn(Mono.error(new ValidationException(
                List.of("El campo correo_electronico es obligatorio", "El campo clave es obligatorio"))));

        login("{}")
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.code").isEqualTo("VALIDATION_ERROR")
                .jsonPath("$.errors.length()").isEqualTo(2);
    }

    @Test
    void shouldReturnBadRequestOnMalformedJson() {
        login("no es json")
                .expectStatus().isBadRequest()
                .expectBody().jsonPath("$.code").isEqualTo("INVALID_REQUEST_BODY");
    }
}
