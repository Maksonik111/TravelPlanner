package com.student.travel_planner.config;

import com.student.travel_planner.model.Role;
import com.student.travel_planner.model.User;
import com.student.travel_planner.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

// Создаёт Admin пользователя при старте приложения, если его ещё нет.
@Configuration
@RequiredArgsConstructor
public class AdminBootstrapConfig {

    @Value("${app.bootstrap.admin.username:admin}")
    private String adminUsername;

    @Value("${app.bootstrap.admin.password:admin}")
    private String adminPassword;

    @Bean
    public CommandLineRunner adminBootstrap(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        return args -> {
            if (userRepository.existsByUsername(adminUsername)) {
                return;
            }

            User admin = new User();
            admin.setUsername(adminUsername);
            admin.setEmail(adminUsername + "@local");
            admin.setFullName("Администратор");
            admin.setPassword(passwordEncoder.encode(adminPassword));
            admin.setRole(Role.ROLE_ADMIN);

            userRepository.save(admin);
        };
    }
}
