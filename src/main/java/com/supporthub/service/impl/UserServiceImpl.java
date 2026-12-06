
package com.supporthub.service.impl;

import java.util.List;
import java.util.Optional;

import org.springframework.security.core.session.SessionInformation;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.supporthub.entity.User;
import com.supporthub.enums.Role;
import com.supporthub.repository.UserRepository;
import com.supporthub.service.UserService;
import com.supporthub.validation.PasswordRules;
import com.supporthub.validation.UserInputRules;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final SessionRegistry sessionRegistry;

    @Override
    public User registerUser(User user) {

        if (user == null) {
            throw new IllegalArgumentException("User details are required.");
        }

        String fullName = UserInputRules.normalizeFullName(user.getFullName());
        String email = UserInputRules.normalizeEmail(user.getEmail());
        PasswordRules.validate(user.getPassword());
        String skills = UserInputRules.normalizeSkills(user.getSkills());

        if (userRepository.existsByEmail(email)) {
            throw new IllegalArgumentException("Email already registered");
        }

        User employee = new User();
        employee.setFullName(fullName);
        employee.setEmail(email);
        employee.setSkills(skills);
        employee.setRole(Role.EMPLOYEE);
        employee.setActive(true);
        employee.setPassword(passwordEncoder.encode(user.getPassword()));

        return userRepository.save(employee);
    }

    @Override
    public User createAdmin(
            String fullName, String email, String password, String skills) {

        String validatedName = UserInputRules.normalizeFullName(fullName);
        String validatedEmail = UserInputRules.normalizeEmail(email);
        PasswordRules.validate(password);
        String validatedSkills = UserInputRules.normalizeSkills(skills);

        if (userRepository.existsByEmail(validatedEmail)) {
            throw new IllegalArgumentException("Email already registered");
        }

        // Build a new entity instead of persisting client-bound entity fields.
        User admin = new User();
        admin.setFullName(validatedName);
        admin.setEmail(validatedEmail);
        admin.setPassword(passwordEncoder.encode(password));
        admin.setSkills(validatedSkills);
        admin.setRole(Role.ADMIN);
        admin.setActive(true);

        return userRepository.save(admin);
    }

    @Override
    public Optional<User> getUserById(Long id) {
        return userRepository.findById(id);
    }

    @Override
    public Optional<User> getUserByEmail(String email) {
        return userRepository.findByEmail(email);
    }

    @Override
    public List<User> getAllUsers() {
        return userRepository.findAll();
    }

    @Override
    public void deleteUser(Long id) {
        userRepository.deleteById(id);
    }

    @Override
    public void updateUserStatus(Long id, boolean active) {

        User user = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("User not found"));

        user.setActive(active);
        userRepository.save(user);

        if (!active) {
            expireUserSessions(user.getEmail());
        }
    }

    // Expires all authenticated sessions belonging to the given email.
    private void expireUserSessions(String email) {

        for (Object principal : sessionRegistry.getAllPrincipals()) {

            boolean matchingUser = false;

            if (principal instanceof UserDetails userDetails) {
                matchingUser = email.equalsIgnoreCase(
                        userDetails.getUsername());
            } else if (principal instanceof String username) {
                matchingUser = email.equalsIgnoreCase(username);
            }

            if (matchingUser) {

                List<SessionInformation> sessions =
                        sessionRegistry.getAllSessions(principal, false);

                for (SessionInformation session : sessions) {
                    session.expireNow();
                }
            }
        }
    }

    // Updates the role and expires existing sessions.
    @Override
    public void updateUserRole(Long id, Role role) {

        if (role == null || role == Role.SUPER_ADMIN) {
            throw new IllegalArgumentException(
                    "SUPER_ADMIN cannot be assigned through user role management.");
        }

        User user = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("User not found"));

        if (user.getRole() == Role.SUPER_ADMIN) {
            throw new IllegalArgumentException(
                    "SUPER_ADMIN accounts cannot be modified through user role management.");
        }

        user.setRole(role);
        userRepository.save(user);

        // Force the user to log in again with the updated role.
        expireUserSessions(user.getEmail());
    }

    @Override
    public void updateProfileImagePath(Long id, String imagePath) {

        User user = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("User not found"));

        user.setProfileImagePath(imagePath);
        userRepository.save(user);
    }

    @Override
    public void updateBackgroundImagePath(Long id, String imagePath) {

        User user = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("User not found"));

        user.setBackgroundImagePath(imagePath);
        userRepository.save(user);
    }

    @Override
    public void updateProfile(Long id, String fullName, String skills) {

        User user = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("User not found"));

        user.setFullName(UserInputRules.normalizeFullName(fullName));
        user.setSkills(UserInputRules.normalizeSkills(skills));

        userRepository.save(user);
    }

    @Override
    public void changePassword(
            Long id,
            String currentPassword,
            String newPassword) {

        User user = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("User not found"));

        if (currentPassword == null || currentPassword.isBlank()) {
            throw new IllegalArgumentException(
                    "Current password is required");
        }

        if (!passwordEncoder.matches(
                currentPassword, user.getPassword())) {
            throw new IllegalArgumentException(
                    "Current password is incorrect");
        }

        PasswordRules.validate(newPassword);

        if (passwordEncoder.matches(
                newPassword, user.getPassword())) {
            throw new IllegalArgumentException(
                    "New password must be different from your current password");
        }

        user.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(user);

        // Invalidate all sessions using the previous password.
        expireUserSessions(user.getEmail());
    }

 // Resets the password after successful OTP verification.
    @Override
    public void resetPassword(String email, String newPassword) {

        String normalizedEmail = UserInputRules.normalizeEmail(email);

        User user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new RuntimeException("User not found"));

        PasswordRules.validate(newPassword);

        if (passwordEncoder.matches(
                newPassword, user.getPassword())) {
            throw new IllegalArgumentException(
                    "New password must be different from your current password");
        }

        user.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(user);

        // Invalidate all existing sessions after password reset.
        expireUserSessions(user.getEmail());
    }
}
