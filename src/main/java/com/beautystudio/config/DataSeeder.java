package com.beautystudio.config;

import com.beautystudio.model.Category;
import com.beautystudio.model.Role;
import com.beautystudio.model.User;
import com.beautystudio.repository.CategoryRepository;
import com.beautystudio.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class DataSeeder implements CommandLineRunner {
    private final UserRepository users;
    private final CategoryRepository categories;
    private final PasswordEncoder encoder;

    @Value("${app.admin.email}") private String adminEmail;
    @Value("${app.admin.password:}") private String adminPassword;

    @Override
    public void run(String... args) {
        if (adminPassword.isBlank()) {
            log.warn("ADMIN_PASSWORD not set: default admin user not created");
        } else if (!users.existsByEmail(adminEmail.toLowerCase())) {
            User a = new User();
            a.setEmail(adminEmail.toLowerCase());
            a.setPassword(encoder.encode(adminPassword));
            a.setFirstName("Studio");
            a.setLastName("Owner");
            a.setRole(Role.ADMIN);
            users.save(a);
            log.info("Admin user created: {}", a.getEmail());
        }
        if (categories.count() == 0) {
            List.of("Nails", "Lashes").forEach(n -> { Category c = new Category(); c.setName(n); categories.save(c); });
        }
    }
}
