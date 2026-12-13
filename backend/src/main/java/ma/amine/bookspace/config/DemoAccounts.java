package ma.amine.bookspace.config;

import lombok.RequiredArgsConstructor;
import ma.amine.bookspace.user.Role;
import ma.amine.bookspace.user.User;
import ma.amine.bookspace.user.UserRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.env.Environment;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
@Order(1)
@Profile("dev")
@RequiredArgsConstructor
public class DemoAccounts implements ApplicationRunner {

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final Environment environment;

    @Override
    public void run(ApplicationArguments args) {
        create("Admin Demo", "admin@bookspace.local", "app.demo.admin-password", Role.ADMIN);
        create("Manager Demo", "manager@bookspace.local", "app.demo.manager-password", Role.MANAGER);
        create("User Demo", "user@bookspace.local", "app.demo.user-password", Role.USER);
    }

    private void create(String name, String email, String passwordProperty, Role role) {
        if (!users.existsByEmail(email)) {
            String password = environment.getRequiredProperty(passwordProperty);
            users.save(new User(name, email, passwordEncoder.encode(password), role));
        }
    }
}
