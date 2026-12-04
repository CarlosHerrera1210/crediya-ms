package co.com.crediya.api;

import co.com.crediya.api.dto.LoginRequest;
import co.com.crediya.api.dto.LoginResponse;
import co.com.crediya.usecase.login.LoginUseCase;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

@Slf4j
@RestController
@RequestMapping(value = "/api/v1/login", produces = MediaType.APPLICATION_JSON_VALUE)
@RequiredArgsConstructor
public class LoginController {

    static final String TOKEN_TYPE = "Bearer";

    private final LoginUseCase loginUseCase;

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public Mono<LoginResponse> login(@RequestBody LoginRequest request) {
        log.info("POST /api/v1/login - solicitud de inicio de sesion recibida");
        return loginUseCase.login(request.email(), request.password())
                .map(result -> new LoginResponse(
                        result.getToken().getToken(),
                        TOKEN_TYPE,
                        result.getToken().getExpiresInSeconds(),
                        result.getEmail(),
                        result.getRoleName()));
    }
}
