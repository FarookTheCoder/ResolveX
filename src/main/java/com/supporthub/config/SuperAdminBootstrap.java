package com.supporthub.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.supporthub.entity.User;
import com.supporthub.enums.Role;
import com.supporthub.repository.UserRepository;
import com.supporthub.validation.PasswordRules;
import com.supporthub.validation.UserInputRules;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Creates the first Super Admin only when explicitly enabled through
 * deployment environment variables. Existing Super Admin accounts are
 * never replaced or modified by this bootstrap.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class SuperAdminBootstrap implements ApplicationRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${resolvex.bootstrap.super-admin.enabled:false}")
    private boolean enabled;

    @Value("${resolvex.bootstrap.super-admin.full-name:}")
    private String fullName;

    @Value("${resolvex.bootstrap.super-admin.email:}")
    private String email;

    @Value("${resolvex.bootstrap.super-admin.password:}")
    private String password;

    @Override
    public void run(ApplicationArguments args) {

        if (!enabled) {
            return;
        }

        if (userRepository.countByRole(Role.SUPER_ADMIN) > 0) {
            log.info("Super Admin bootstrap skipped: a Super Admin already exists.");
            return;
        }

        String validatedName = UserInputRules.normalizeFullName(fullName);
        String validatedEmail = UserInputRules.normalizeEmail(email);
        PasswordRules.validate(password);

        if (userRepository.existsByEmail(validatedEmail)) {
            throw new IllegalStateException(
                    "Cannot bootstrap Super Admin: the configured email is already used by another account.");
        }

        User superAdmin = new User();
        superAdmin.setFullName(validatedName);
        superAdmin.setEmail(validatedEmail);
        superAdmin.setPassword(passwordEncoder.encode(password));
        superAdmin.setRole(Role.SUPER_ADMIN);
        superAdmin.setActive(true);

        userRepository.save(superAdmin);

        log.info("Initial Super Admin account created successfully from bootstrap configuration.");
    }
}
