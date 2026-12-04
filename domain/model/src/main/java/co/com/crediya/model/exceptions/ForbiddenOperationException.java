package co.com.crediya.model.exceptions;

public class ForbiddenOperationException extends BusinessException {

    public static final String CODE = "FORBIDDEN";

    public ForbiddenOperationException(String message) {
        super(CODE, message);
    }
}
