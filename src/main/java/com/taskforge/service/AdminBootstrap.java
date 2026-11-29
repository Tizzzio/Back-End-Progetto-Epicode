package com.taskforge.service;

import com.taskforge.domain.Role;
import com.taskforge.domain.User;
import com.taskforge.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AdminBootstrap implements ApplicationRunner {
    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.bootstrap-admin.email:}")
    private String email;
    @Value("${app.bootstrap-admin.password:}")
    private String password;
    @Value("${app.bootstrap-admin.first-name:TaskForge}")
    private String firstName;
    @Value("${app.bootstrap-admin.last-name:Admin}")
    private String lastName;

    @Override
    public void run(ApplicationArguments args) {
        if (email.isBlank() && password.isBlank()) {
            return;
        }
        if (email.isBlank() || password.length() < 12) {
            throw new IllegalStateException("Set both TASKFORGE_ADMIN_EMAIL and a TASKFORGE_ADMIN_PASSWORD of at least 12 characters");
        }
        users.findByEmailIgnoreCase(email).ifPresentOrElse(user -> {
            if (user.getRole() != Role.ADMIN) {
                throw new IllegalStateException("Configured bootstrap account exists but is not an ADMIN");
            }
        }, () -> users.save(new User(email.toLowerCase(), passwordEncoder.encode(password),
                firstName, lastName, Role.ADMIN)));
    }
}
