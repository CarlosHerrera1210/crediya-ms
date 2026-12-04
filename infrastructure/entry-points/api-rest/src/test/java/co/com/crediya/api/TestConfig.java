package co.com.crediya.api;

import co.com.crediya.api.config.SecurityConfig;
import co.com.crediya.api.exception.GlobalExceptionHandler;
import co.com.crediya.api.security.JsonSecurityErrorHandler;
import co.com.crediya.usecase.login.LoginUseCase;
import co.com.crediya.usecase.user.UserUseCase;
import org.mockito.Mockito;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

@Configuration
@EnableAutoConfiguration
@Import({UserController.class, LoginController.class, GlobalExceptionHandler.class,
        SecurityConfig.class, JsonSecurityErrorHandler.class})
public class TestConfig {

    public static final String SECRET_PROPERTY = "security.jwt.secret=test-secret-with-at-least-32-bytes-1234";
    public static final String ISSUER_PROPERTY = "security.jwt.issuer=crediya-test";

    @Bean
    public UserUseCase userUseCase() {
        return Mockito.mock(UserUseCase.class);
    }

    @Bean
    public LoginUseCase loginUseCase() {
        return Mockito.mock(LoginUseCase.class);
    }
}
