package co.com.crediya.consumer;

import co.com.crediya.model.exceptions.ExternalServiceException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.net.SocketTimeoutException;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withException;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class AuthenticationClientAdapterTest {

    private static final String URL = "http://auth/api/v1/usuarios/documento/1020304050";

    private MockRestServiceServer server;
    private AuthenticationClientAdapter adapter;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder().baseUrl("http://auth");
        server = MockRestServiceServer.bindTo(builder).build();
        adapter = new AuthenticationClientAdapter(builder.build());
    }

    @Test
    void shouldReturnTrueWhenUserExists() {
        server.expect(requestTo(URL)).andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("{\"id\":1}", MediaType.APPLICATION_JSON));

        assertTrue(adapter.existsByDocumentNumber("1020304050"));
        server.verify();
    }

    @Test
    void shouldReturnFalseWhenAuthenticationReportsUserNotFound() {
        server.expect(requestTo(URL))
                .andRespond(withStatus(HttpStatus.NOT_FOUND).contentType(MediaType.APPLICATION_JSON)
                        .body("{\"status\":404,\"code\":\"USER_NOT_FOUND\"}"));

        assertFalse(adapter.existsByDocumentNumber("1020304050"));
    }

    @Test
    void shouldFailWhenEndpointDoesNotExist() {
        server.expect(requestTo(URL))
                .andRespond(withStatus(HttpStatus.NOT_FOUND).contentType(MediaType.APPLICATION_JSON)
                        .body("{\"status\":404,\"code\":\"REQUEST_ERROR\"}"));

        assertThrows(ExternalServiceException.class, () -> adapter.existsByDocumentNumber("1020304050"));
    }

    @Test
    void shouldFailOnServerError() {
        server.expect(requestTo(URL)).andRespond(withStatus(HttpStatus.INTERNAL_SERVER_ERROR));

        assertThrows(ExternalServiceException.class, () -> adapter.existsByDocumentNumber("1020304050"));
    }

    @Test
    void shouldFailWhenServiceIsUnreachable() {
        server.expect(requestTo(URL)).andRespond(withException(new SocketTimeoutException("timeout")));

        assertThrows(ExternalServiceException.class, () -> adapter.existsByDocumentNumber("1020304050"));
    }
}
