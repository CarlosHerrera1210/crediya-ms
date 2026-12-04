package co.com.crediya.api;

import co.com.crediya.api.config.SecurityConfig;
import co.com.crediya.api.dto.LoanApplicationRequest;
import co.com.crediya.api.dto.LoanApplicationResponse;
import co.com.crediya.api.mapper.LoanApplicationDtoMapper;
import co.com.crediya.model.loanapplication.LoanApplication;
import co.com.crediya.usecase.loanapplication.LoanApplicationUseCase;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequestMapping(value = "/api/v1/solicitud", produces = MediaType.APPLICATION_JSON_VALUE)
@RequiredArgsConstructor
public class LoanApplicationController {

    private final LoanApplicationUseCase loanApplicationUseCase;

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<LoanApplicationResponse> registerLoanApplication(
            @RequestBody LoanApplicationRequest request, @AuthenticationPrincipal Jwt jwt) {
        log.info("POST /api/v1/solicitud - solicitud de prestamo recibida de {}", jwt.getSubject());
        LoanApplication created = loanApplicationUseCase.registerLoanApplication(
                LoanApplicationDtoMapper.toDomain(request), jwt.getClaimAsString(SecurityConfig.CLAIM_DOCUMENT));
        log.info("POST /api/v1/solicitud - solicitud creada con id {}", created.getId());
        return ResponseEntity.status(HttpStatus.CREATED).body(LoanApplicationDtoMapper.toResponse(created));
    }
}
