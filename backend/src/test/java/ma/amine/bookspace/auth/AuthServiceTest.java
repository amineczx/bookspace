package ma.amine.bookspace.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Duration;
import java.util.Optional;
import ma.amine.bookspace.security.JwtProperties;
import ma.amine.bookspace.security.JwtService;
import ma.amine.bookspace.user.Role;
import ma.amine.bookspace.user.User;
import ma.amine.bookspace.user.UserRepository;
import ma.amine.bookspace.user.UserResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository users;

    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder(4);
    private final JwtService jwtService = new JwtService(
            new JwtProperties("test-secret-0123456789-0123456789-abcdef", Duration.ofMinutes(5)));
    private AuthService authService;

    @BeforeEach
    void setUp() {
        authService = new AuthService(users, passwordEncoder, jwtService);
    }

    @Test
    void registerCreatesUserRoleWithHashedPassword() {
        when(users.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        UserResponse response = authService.register(
                new RegisterRequest("Sara", " Sara@Example.com ", "password123"));

        assertThat(response.email()).isEqualTo("sara@example.com");
        assertThat(response.role()).isEqualTo(Role.USER);
    }

    @Test
    void registerRejectsExistingEmail() {
        when(users.existsByEmail("sara@example.com")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(
                new RegisterRequest("Sara", "sara@example.com", "password123")))
                .isInstanceOf(EmailAlreadyUsedException.class);
        verify(users, never()).save(any());
    }

    @Test
    void loginReturnsTokenForValidPassword() {
        User user = new User("Sara", "sara@example.com", passwordEncoder.encode("password123"), Role.USER);
        when(users.findByEmail("sara@example.com")).thenReturn(Optional.of(user));

        AuthResponse response = authService.login(new LoginRequest("sara@example.com", "password123"));

        assertThat(jwtService.subject(response.token())).contains("sara@example.com");
    }

    @Test
    void loginRejectsWrongPassword() {
        User user = new User("Sara", "sara@example.com", passwordEncoder.encode("password123"), Role.USER);
        when(users.findByEmail("sara@example.com")).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> authService.login(new LoginRequest("sara@example.com", "wrong-password")))
                .isInstanceOf(InvalidCredentialsException.class);
    }
}
