package ma.amine.bookspace.auth;

import java.util.Locale;
import lombok.RequiredArgsConstructor;
import ma.amine.bookspace.security.JwtService;
import ma.amine.bookspace.user.Role;
import ma.amine.bookspace.user.User;
import ma.amine.bookspace.user.UserRepository;
import ma.amine.bookspace.user.UserResponse;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public UserResponse register(RegisterRequest request) {
        String email = normalize(request.email());
        if (users.existsByEmail(email)) {
            throw new EmailAlreadyUsedException();
        }
        User user = new User(request.name().strip(), email,
                passwordEncoder.encode(request.password()), Role.USER);
        return UserResponse.from(users.save(user));
    }

    public AuthResponse login(LoginRequest request) {
        User user = users.findByEmail(normalize(request.email()))
                .filter(found -> passwordEncoder.matches(request.password(), found.getPasswordHash()))
                .orElseThrow(InvalidCredentialsException::new);
        return new AuthResponse(jwtService.generate(user.getEmail()), UserResponse.from(user));
    }

    public static String normalize(String email) {
        return email.strip().toLowerCase(Locale.ROOT);
    }
}
