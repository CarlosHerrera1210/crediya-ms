package co.com.crediya.api.exception;

import co.com.crediya.api.dto.ErrorResponse;
import co.com.crediya.model.exceptions.BusinessException;
import co.com.crediya.model.exceptions.DocumentAlreadyRegisteredException;
import co.com.crediya.model.exceptions.EmailAlreadyRegisteredException;
import co.com.crediya.model.exceptions.ForbiddenOperationException;
import co.com.crediya.model.exceptions.InvalidCredentialsException;
import co.com.crediya.model.exceptions.UserNotFoundException;
import co.com.crediya.model.exceptions.ValidationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.ServerWebInputException;

import java.time.Instant;
import java.util.List;

/**
 * Translates every exception into a controlled JSON response so API clients
 * never receive stack traces or unexpected messages.
 * Authentication (401) and authorization (403) errors from the security filter are written by
 * {@link co.com.crediya.api.security.JsonSecurityErrorHandler} with the same format.
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(ValidationException.class)
    public ResponseEntity<ErrorResponse> handleValidation(ValidationException ex, ServerWebExchange exchange) {
        log.warn("Error de validacion en {}: {}", path(exchange), ex.getErrors());
        return build(HttpStatus.BAD_REQUEST, ex.getCode(), ex.getMessage(), ex.getErrors(), exchange);
    }

    @ExceptionHandler(InvalidCredentialsException.class)
    public ResponseEntity<ErrorResponse> handleInvalidCredentials(InvalidCredentialsException ex,
                                                                  ServerWebExchange exchange) {
        log.warn("Credenciales invalidas en {}", path(exchange));
        return build(HttpStatus.UNAUTHORIZED, ex.getCode(), ex.getMessage(), List.of(), exchange);
    }

    @ExceptionHandler(ForbiddenOperationException.class)
    public ResponseEntity<ErrorResponse> handleForbidden(ForbiddenOperationException ex, ServerWebExchange exchange) {
        log.warn("Operacion no permitida en {}: {}", path(exchange), ex.getMessage());
        return build(HttpStatus.FORBIDDEN, ex.getCode(), ex.getMessage(), List.of(), exchange);
    }

    @ExceptionHandler({EmailAlreadyRegisteredException.class, DocumentAlreadyRegisteredException.class})
    public ResponseEntity<ErrorResponse> handleAlreadyRegistered(BusinessException ex, ServerWebExchange exchange) {
        log.warn("Conflicto en {}: {}", path(exchange), ex.getMessage());
        return build(HttpStatus.CONFLICT, ex.getCode(), ex.getMessage(), List.of(), exchange);
    }

    @ExceptionHandler(UserNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleUserNotFound(UserNotFoundException ex, ServerWebExchange exchange) {
        log.warn("Recurso no encontrado en {}: {}", path(exchange), ex.getMessage());
        return build(HttpStatus.NOT_FOUND, ex.getCode(), ex.getMessage(), List.of(), exchange);
    }

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ErrorResponse> handleBusiness(BusinessException ex, ServerWebExchange exchange) {
        log.warn("Regla de negocio incumplida en {}: {}", path(exchange), ex.getMessage());
        return build(HttpStatus.UNPROCESSABLE_CONTENT, ex.getCode(), ex.getMessage(), List.of(), exchange);
    }

    /**
     * Unreadable JSON, wrong field types or a path variable with an invalid format.
     */
    @ExceptionHandler(ServerWebInputException.class)
    public ResponseEntity<ErrorResponse> handleInput(ServerWebInputException ex, ServerWebExchange exchange) {
        MethodParameter parameter = ex.getMethodParameter();
        if (parameter != null && parameter.hasParameterAnnotation(PathVariable.class)) {
            String name = parameter.getParameterAnnotation(PathVariable.class).value();
            log.warn("Parametro invalido en {}: {}", path(exchange), name);
            return build(HttpStatus.BAD_REQUEST, "INVALID_PARAMETER",
                    "El parámetro " + name + " tiene un formato inválido", List.of(), exchange);
        }
        log.warn("Cuerpo de la peticion invalido en {}: {}", path(exchange), ex.getReason());
        return build(HttpStatus.BAD_REQUEST, "INVALID_REQUEST_BODY",
                "El cuerpo de la petición es inválido o algún campo tiene un formato incorrecto "
                        + "(ej. salario_base debe ser numérico y fecha_nacimiento con formato yyyy-MM-dd)",
                List.of(), exchange);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleUnexpected(Exception ex, ServerWebExchange exchange) {
        if (ex instanceof org.springframework.web.ErrorResponse springError) {
            // Standard WebFlux errors (404, 405, 415, ...) keep their status but use our response format.
            HttpStatusCode status = springError.getStatusCode();
            log.warn("Error de peticion en {}: {}", path(exchange), ex.getMessage());
            String reason = status instanceof HttpStatus httpStatus ? httpStatus.getReasonPhrase() : "Request error";
            return build(status, "REQUEST_ERROR", reason, List.of(), exchange);
        }
        log.error("Error inesperado procesando {}", path(exchange), ex);
        return build(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR",
                "Ocurrió un error inesperado, por favor intente más tarde", List.of(), exchange);
    }

    private static ResponseEntity<ErrorResponse> build(HttpStatusCode status, String code, String message,
                                                       List<String> errors, ServerWebExchange exchange) {
        ErrorResponse body = new ErrorResponse(Instant.now(), status.value(), code, message, errors, path(exchange));
        return ResponseEntity.status(status).body(body);
    }

    private static String path(ServerWebExchange exchange) {
        return exchange.getRequest().getPath().value();
    }
}
