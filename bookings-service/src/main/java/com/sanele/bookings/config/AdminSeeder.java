package com.sanele.bookings.config;

import com.sanele.bookings.entity.Role;
import com.sanele.bookings.entity.User;
import com.sanele.bookings.repository.UserRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

/**
 * Provisions the initial administrator account on startup from the {@code ADMIN_EMAIL} /
 * {@code ADMIN_PASSWORD} environment variables. This is the only way an {@code ADMIN} account is
 * created (the public {@code /auth/register} endpoint always creates plain users).
 *
 * <p>If either variable is blank, or an account with that email already exists, this is a no-op —
 * so it is safe to leave configured across restarts.</p>
 */
@Slf4j
@Component
public class AdminSeeder implements ApplicationRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final String adminEmail;
    private final String adminPassword;

    public AdminSeeder(UserRepository userRepository,
                       PasswordEncoder passwordEncoder,
                       @Value("${app.security.admin.email:}") String adminEmail,
                       @Value("${app.security.admin.password:}") String adminPassword) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.adminEmail = adminEmail;
        this.adminPassword = adminPassword;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!StringUtils.hasText(adminEmail) || !StringUtils.hasText(adminPassword)) {
            log.info("Admin seeding skipped (ADMIN_EMAIL / ADMIN_PASSWORD not set).");
            return;
        }
        String email = adminEmail.toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(email)) {
            log.info("Admin account {} already exists — seeding skipped.", email);
            return;
        }
        userRepository.save(User.builder()
                .email(email)
                .password(passwordEncoder.encode(adminPassword))
                .role(Role.ADMIN)
                .build());
        log.info("Seeded administrator account: {}", email);
    }
}
