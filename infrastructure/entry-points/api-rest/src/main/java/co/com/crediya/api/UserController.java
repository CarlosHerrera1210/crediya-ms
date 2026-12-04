package co.com.crediya.api;

import co.com.crediya.api.dto.UserRequest;
import co.com.crediya.api.dto.UserResponse;
import co.com.crediya.api.mapper.UserDtoMapper;
import co.com.crediya.api.security.AuthenticatedUserMapper;
import co.com.crediya.usecase.user.UserUseCase;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * Role rules for these endpoints live in {@link co.com.crediya.api.config.SecurityConfig}.
 */
@Slf4j
@RestController
@RequestMapping(value = "/api/v1/usuarios", produces = MediaType.APPLICATION_JSON_VALUE)
@RequiredArgsConstructor
public class UserController {

    private final UserUseCase userUseCase;

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public Mono<ResponseEntity<UserResponse>> registerUser(@RequestBody UserRequest request,
                                                           @AuthenticationPrincipal Jwt caller) {
        log.info("POST /api/v1/usuarios - solicitud de registro recibida de {}", caller.getSubject());
        return userUseCase.registerUser(UserDtoMapper.toDomain(request))
                .doOnNext(created -> log.info("POST /api/v1/usuarios - usuario creado con id {}", created.getId()))
                .map(created -> ResponseEntity.status(HttpStatus.CREATED).body(UserDtoMapper.toResponse(created)));
    }

    @GetMapping
    public Flux<UserResponse> listUsers() {
        log.info("GET /api/v1/usuarios - consulta de todos los usuarios");
        return userUseCase.listUsers().map(UserDtoMapper::toResponse);
    }

    @GetMapping("/{id}")
    public Mono<UserResponse> getUserById(@PathVariable("id") Long id) {
        log.info("GET /api/v1/usuarios/{} - consulta de usuario por id", id);
        return userUseCase.getUserById(id).map(UserDtoMapper::toResponse);
    }

    @GetMapping("/documento/{documento}")
    public Mono<UserResponse> getUserByDocumentNumber(@PathVariable("documento") String documentNumber,
                                                      @AuthenticationPrincipal Jwt caller) {
        log.info("GET /api/v1/usuarios/documento/{} - consulta de usuario por documento", documentNumber);
        return userUseCase.getUserByDocumentNumber(documentNumber, AuthenticatedUserMapper.from(caller))
                .map(UserDtoMapper::toResponse);
    }
}
