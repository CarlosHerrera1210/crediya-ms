package co.com.crediya.model.exceptions;

public class InvalidCredentialsException extends BusinessException {

    public static final String CODE = "INVALID_CREDENTIALS";

    public InvalidCredentialsException() {
        super(CODE, "Correo electrónico o clave incorrectos");
    }
}
