package co.com.crediya.model.exceptions;

import lombok.Getter;

/**
 * Technical failure while talking to another microservice (unreachable, timeout, unexpected answer).
 */
@Getter
public class ExternalServiceException extends RuntimeException {

    public static final String CODE = "EXTERNAL_SERVICE_UNAVAILABLE";

    private final String service;

    public ExternalServiceException(String service, String message, Throwable cause) {
        super(message, cause);
        this.service = service;
    }
}
