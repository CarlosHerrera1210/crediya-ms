package co.com.crediya.model.client.gateways;

/**
 * Access to the clients registered in the authentication microservice.
 */
public interface ClientGateway {

    /**
     * @return true when a user with this identity document is registered.
     * @throws co.com.crediya.model.exceptions.ExternalServiceException when the check cannot be completed.
     */
    boolean existsByDocumentNumber(String documentNumber);
}
