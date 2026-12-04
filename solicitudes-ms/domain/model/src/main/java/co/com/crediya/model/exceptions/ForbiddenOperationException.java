package co.com.crediya.model.exceptions;

/**
 * The authenticated user is not allowed to perform the requested operation.
 */
public class ForbiddenOperationException extends BusinessException {

    public static final String CODE = "FORBIDDEN";

    public ForbiddenOperationException(String message) {
        super(CODE, message);
    }
}
