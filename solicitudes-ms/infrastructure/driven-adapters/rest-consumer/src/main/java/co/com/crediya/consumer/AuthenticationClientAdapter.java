package co.com.crediya.consumer;

import co.com.crediya.model.client.gateways.ClientGateway;
import co.com.crediya.model.exceptions.ExternalServiceException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * Validates clients against the crediya-autenticacion-ms microservice.
 */
@Slf4j
@Component
public class AuthenticationClientAdapter implements ClientGateway {

    static final String SERVICE_NAME = "crediya-autenticacion-ms";
    static final String USER_BY_DOCUMENT_PATH = "/api/v1/usuarios/documento/{documento}";
    /** Error code returned by the authentication service when the user does not exist. */
    static final String USER_NOT_FOUND_CODE = "USER_NOT_FOUND";

    private final RestClient restClient;

    public AuthenticationClientAdapter(RestClient authenticationRestClient) {
        this.restClient = authenticationRestClient;
    }

    @Override
    public boolean existsByDocumentNumber(String documentNumber) {
        log.info("Consultando cliente con documento {} en {}", documentNumber, SERVICE_NAME);
        try {
            restClient.get()
                    .uri(USER_BY_DOCUMENT_PATH, documentNumber)
                    .retrieve()
                    .toBodilessEntity();
            log.info("Cliente con documento {} encontrado", documentNumber);
            return true;
        } catch (HttpClientErrorException.NotFound e) {
            if (e.getResponseBodyAsString().contains(USER_NOT_FOUND_CODE)) {
                log.info("Cliente con documento {} no registrado", documentNumber);
                return false;
            }
            // A 404 without the business code means the endpoint itself was not found.
            throw unavailable(documentNumber, e);
        } catch (RestClientException e) {
            throw unavailable(documentNumber, e);
        }
    }

    private static ExternalServiceException unavailable(String documentNumber, Exception cause) {
        log.error("Fallo consultando el cliente con documento {} en {}: {}",
                documentNumber, SERVICE_NAME, cause.getMessage());
        return new ExternalServiceException(SERVICE_NAME,
                "No fue posible validar el cliente en " + SERVICE_NAME, cause);
    }
}
