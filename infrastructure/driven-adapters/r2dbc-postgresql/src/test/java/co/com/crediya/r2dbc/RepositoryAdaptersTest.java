package co.com.crediya.r2dbc;

import co.com.crediya.model.exceptions.DocumentAlreadyRegisteredException;
import co.com.crediya.model.exceptions.EmailAlreadyRegisteredException;
import co.com.crediya.model.exceptions.ValidationException;
import co.com.crediya.model.user.User;
import co.com.crediya.r2dbc.entity.RoleData;
import co.com.crediya.r2dbc.entity.UserData;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class RepositoryAdaptersTest {

    private UserReactiveRepository userRepository;
    private RoleReactiveRepository roleRepository;
    private UserRepositoryAdapter userAdapter;
    private RoleRepositoryAdapter roleAdapter;

    @BeforeEach
    void setUp() {
        userRepository = mock(UserReactiveRepository.class);
        roleRepository = mock(RoleReactiveRepository.class);
        userAdapter = new UserRepositoryAdapter(userRepository);
        roleAdapter = new RoleRepositoryAdapter(roleRepository);
    }

    private static User user() {
        return User.builder()
                .names("Ana").lastNames("Perez")
                .birthDate(LocalDate.of(1990, 5, 20))
                .email("ana@mail.com")
                .baseSalary(new BigDecimal("1000"))
                .documentNumber("1020304050")
                .roleId(3)
                .password("$2a$hash")
                .build();
    }

    @Test
    void shouldMapAllFieldsWhenSaving() {
        when(userRepository.save(any(UserData.class))).thenAnswer(inv -> {
            UserData data = inv.getArgument(0);
            assertNull(data.getId());
            assertEquals("$2a$hash", data.getPassword());
            assertEquals(3, data.getRoleId());
            return Mono.just(data.toBuilder().id(1L).build());
        });

        StepVerifier.create(userAdapter.save(user()))
                .assertNext(saved -> {
                    assertEquals(1L, saved.getId());
                    assertEquals("1020304050", saved.getDocumentNumber());
                    assertEquals(LocalDate.of(1990, 5, 20), saved.getBirthDate());
                })
                .verifyComplete();
    }

    @Test
    void shouldTranslateEmailUniqueConstraintViolation() {
        when(userRepository.save(any(UserData.class)))
                .thenReturn(Mono.error(new DataIntegrityViolationException("uk_usuarios_correo")));

        StepVerifier.create(userAdapter.save(user())).expectError(EmailAlreadyRegisteredException.class).verify();
    }

    @Test
    void shouldTranslateDocumentUniqueConstraintViolation() {
        when(userRepository.save(any(UserData.class))).thenReturn(Mono.error(
                new DataIntegrityViolationException("duplicate key value violates unique constraint "
                        + "\"uk_usuarios_documento\"")));

        StepVerifier.create(userAdapter.save(user())).expectError(DocumentAlreadyRegisteredException.class).verify();
    }

    @Test
    void shouldTranslateRoleForeignKeyViolation() {
        when(userRepository.save(any(UserData.class)))
                .thenReturn(Mono.error(new DataIntegrityViolationException("violates fk_usuarios_rol")));

        StepVerifier.create(userAdapter.save(user())).expectError(ValidationException.class).verify();
    }

    @Test
    void shouldDelegateQueries() {
        UserData data = UserRepositoryAdapter.toData(user()).toBuilder().id(7L).build();
        when(userRepository.existsByEmail("ana@mail.com")).thenReturn(Mono.just(true));
        when(userRepository.existsByDocumentNumber("1020304050")).thenReturn(Mono.just(false));
        when(userRepository.findByEmail("ana@mail.com")).thenReturn(Mono.just(data));
        when(userRepository.findByDocumentNumber("1020304050")).thenReturn(Mono.just(data));
        when(userRepository.findById(7L)).thenReturn(Mono.just(data));
        when(userRepository.findAll()).thenReturn(Flux.just(data, data));

        StepVerifier.create(userAdapter.existsByEmail("ana@mail.com")).expectNext(true).verifyComplete();
        StepVerifier.create(userAdapter.existsByDocumentNumber("1020304050")).expectNext(false).verifyComplete();
        StepVerifier.create(userAdapter.findByEmail("ana@mail.com"))
                .assertNext(u -> assertEquals("$2a$hash", u.getPassword())).verifyComplete();
        StepVerifier.create(userAdapter.findByDocumentNumber("1020304050"))
                .assertNext(u -> assertEquals(7L, u.getId())).verifyComplete();
        StepVerifier.create(userAdapter.findById(7L)).expectNextCount(1).verifyComplete();
        StepVerifier.create(userAdapter.findAll()).expectNextCount(2).verifyComplete();
    }

    @Test
    void shouldMapRoles() {
        RoleData admin = RoleData.builder().id(1).name("ADMIN").description("Administrador").build();
        when(roleRepository.findById(1)).thenReturn(Mono.just(admin));
        when(roleRepository.findByName("ADMIN")).thenReturn(Mono.just(admin));
        when(roleRepository.existsById(9)).thenReturn(Mono.just(false));

        StepVerifier.create(roleAdapter.findById(1))
                .assertNext(role -> assertEquals("ADMIN", role.getName())).verifyComplete();
        StepVerifier.create(roleAdapter.findByName("ADMIN"))
                .assertNext(role -> assertEquals("Administrador", role.getDescription())).verifyComplete();
        StepVerifier.create(roleAdapter.existsById(9)).expectNext(false).verifyComplete();
    }
}
