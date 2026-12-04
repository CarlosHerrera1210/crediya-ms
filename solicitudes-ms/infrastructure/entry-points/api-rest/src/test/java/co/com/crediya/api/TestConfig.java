package co.com.crediya.api;

import co.com.crediya.api.config.SecurityConfig;
import co.com.crediya.api.exception.GlobalExceptionHandler;
import co.com.crediya.api.security.JsonSecurityErrorHandler;
import co.com.crediya.usecase.loanapplication.LoanApplicationUseCase;
import org.mockito.Mockito;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

@Configuration
@EnableAutoConfiguration
@Import({LoanApplicationController.class, GlobalExceptionHandler.class, SecurityConfig.class,
        JsonSecurityErrorHandler.class})
public class TestConfig {

    public static final String SECRET = "test-secret-with-at-least-32-bytes-1234";
    public static final String ISSUER = "crediya-autenticacion-ms";
    public static final String SECRET_PROPERTY = "security.jwt.secret=" + SECRET;
    public static final String ISSUER_PROPERTY = "security.jwt.issuer=" + ISSUER;

    @Bean
    public LoanApplicationUseCase loanApplicationUseCase() {
        return Mockito.mock(LoanApplicationUseCase.class);
    }
}
