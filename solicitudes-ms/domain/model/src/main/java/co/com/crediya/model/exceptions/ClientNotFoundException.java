package co.com.crediya.model.exceptions;

public class ClientNotFoundException extends BusinessException {

    public static final String CODE = "CLIENT_NOT_FOUND";

    public ClientNotFoundException(String documentNumber) {
        super(CODE, "No existe un cliente registrado con el documento de identidad " + documentNumber);
    }
}
