package co.com.crediya.consumer.config;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.headerDoesNotExist;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class BearerTokenForwardingInterceptorTest {

    private MockRestServiceServer server;
    private RestClient client;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder()
                .baseUrl("http://auth")
                .requestInterceptor(new BearerTokenForwardingInterceptor());
        server = MockRestServiceServer.bindTo(builder).build();
        client = builder.build();
    }

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void shouldForwardTheCallersAccessToken() {
        Jwt jwt = Jwt.withTokenValue("caller-token").header("alg", "HS256").subject("cliente@mail.com").build();
        SecurityContextHolder.getContext().setAuthentication(new TestingAuthenticationToken("cliente", jwt));
        server.expect(header(HttpHeaders.AUTHORIZATION, "Bearer caller-token"))
                .andRespond(withSuccess("{}", MediaType.APPLICATION_JSON));

        client.get().uri("/ping").retrieve().toBodilessEntity();

        server.verify();
    }

    @Test
    void shouldNotSendAuthorizationWithoutAuthenticatedCaller() {
        server.expect(headerDoesNotExist(HttpHeaders.AUTHORIZATION))
                .andRespond(withSuccess("{}", MediaType.APPLICATION_JSON));

        client.get().uri("/ping").retrieve().toBodilessEntity();

        server.verify();
    }
}
