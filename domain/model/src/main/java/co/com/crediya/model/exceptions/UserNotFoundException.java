package co.com.crediya.model.exceptions;

public class UserNotFoundException extends BusinessException {

    public static final String CODE = "USER_NOT_FOUND";

    public UserNotFoundException(Long id) {
        this("No existe un usuario con id " + id);
    }

    private UserNotFoundException(String message) {
        super(CODE, message);
    }

    public static UserNotFoundException byDocumentNumber(String documentNumber) {
        return new UserNotFoundException("No existe un usuario con documento de identidad " + documentNumber);
    }
}
