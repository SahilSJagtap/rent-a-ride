package com.rentaride.config;

import com.rentaride.entity.Role;
import com.rentaride.entity.RoleName;
import com.rentaride.entity.User;
import com.rentaride.entity.UserStatus;
import com.rentaride.repository.RoleRepository;
import com.rentaride.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.Set;

/** Seeds the three roles and (optionally) the first ADMIN. Safe to run on every startup. */
@Slf4j
@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final RoleRepository roleRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${rentaride.admin.email}")
    private String adminEmail;

    @Value("${rentaride.admin.password:}")
    private String adminPassword;

    @Value("${rentaride.admin.full-name}")
    private String adminFullName;

    @Override
    @Transactional
    public void run(String... args) {
        for (RoleName roleName : RoleName.values()) {
            if (roleRepository.findByName(roleName).isEmpty()) {
                roleRepository.save(new Role(roleName));
                log.info("Seeded role {}", roleName);
            }
        }

        if (adminPassword == null || adminPassword.length() < 8) {
            log.warn("ADMIN_PASSWORD is not set (or shorter than 8 chars): admin user was NOT seeded.");
            return;
        }
        String email = adminEmail.trim().toLowerCase();
        if (userRepository.existsByEmail(email)) {
            return;
        }
        Role adminRole = roleRepository.findByName(RoleName.ADMIN).orElseThrow();
        User admin = new User();
        admin.setFullName(adminFullName);
        admin.setEmail(email);
        admin.setPasswordHash(passwordEncoder.encode(adminPassword));
        admin.setStatus(UserStatus.ACTIVE);
        admin.setRoles(new HashSet<>(Set.of(adminRole)));
        userRepository.save(admin);
        log.info("Seeded admin user {}", email);
    }
}
