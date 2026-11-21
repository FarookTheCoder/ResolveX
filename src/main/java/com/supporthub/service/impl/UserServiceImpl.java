
package com.supporthub.service.impl;

import java.util.List;
import java.util.Optional;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.supporthub.entity.User;
import com.supporthub.enums.Role;
import com.supporthub.repository.UserRepository;
import com.supporthub.service.UserService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    // Registers a new employee account after checking for duplicate email.
    // Encodes the password before saving the user.
    @Override
    public User registerUser(User user) {

        if (userRepository.existsByEmail(user.getEmail())) {
            throw new IllegalArgumentException("Email already registered");
        }

        user.setRole(Role.EMPLOYEE);
        user.setPassword(passwordEncoder.encode(user.getPassword()));

        return userRepository.save(user);
    }

    // Creates a regular Admin account after checking for duplicate email.
    // Assigns the ADMIN role, activates the account and encodes the password.
    @Override
    public User createAdmin(User user) {

        if (userRepository.existsByEmail(user.getEmail())) {
            throw new IllegalArgumentException("Email already registered");
        }

        user.setRole(Role.ADMIN);
        user.setActive(true);
        user.setPassword(passwordEncoder.encode(user.getPassword()));

        return userRepository.save(user);
    }

    // Retrieves a user using their unique ID.
    @Override
    public Optional<User> getUserById(Long id) {
        return userRepository.findById(id);
    }

    // Retrieves a user using their email address.
    @Override
    public Optional<User> getUserByEmail(String email) {
        return userRepository.findByEmail(email);
    }

    // Retrieves all registered users from the database.
    @Override
    public List<User> getAllUsers() {
        return userRepository.findAll();
    }

    // Deletes a user account using the user's ID.
    @Override
    public void deleteUser(Long id) {
        userRepository.deleteById(id);
    }

    // Activates or deactivates a user account.
    @Override
    public void updateUserStatus(Long id, boolean active) {

        User user = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("User not found"));

        user.setActive(active);
        userRepository.save(user);
    }

    // Updates the role assigned to a user.
    @Override
    public void updateUserRole(Long id, Role role) {

        User user = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("User not found"));

        user.setRole(role);
        userRepository.save(user);
    }

    // Updates the stored path of a user's profile photo.
    @Override
    public void updateProfileImagePath(Long id, String imagePath) {

        User user = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("User not found"));

        user.setProfileImagePath(imagePath);
        userRepository.save(user);
    }

    // Updates the stored path of a user's background cover image.
    @Override
    public void updateBackgroundImagePath(Long id, String imagePath) {

        User user = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("User not found"));

        user.setBackgroundImagePath(imagePath);
        userRepository.save(user);
    }

    // Updates a user's full name and skills without changing
    // their email, password, role, account status or images.
    @Override
    public void updateProfile(Long id, String fullName, String skills) {

        User user = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("User not found"));

        if (fullName == null || fullName.trim().isEmpty()) {
            throw new IllegalArgumentException("Full name cannot be empty");
        }

        user.setFullName(fullName.trim());
        user.setSkills(skills == null ? null : skills.trim());

        userRepository.save(user);
    }

    // Changes the password only after verifying the current password.
    // Stores the new password using the configured password encoder.
    @Override
    public void changePassword(Long id, String currentPassword, String newPassword) {

        User user = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("User not found"));

        if (currentPassword == null || currentPassword.isBlank()) {
            throw new IllegalArgumentException("Current password is required");
        }
        if (!passwordEncoder.matches(currentPassword, user.getPassword())) {
            throw new IllegalArgumentException("Current password is incorrect");
        }

        if (newPassword == null || newPassword.length() < 8) {
            throw new IllegalArgumentException(
                    "New password must contain at least 8 characters");
        }

        if (passwordEncoder.matches(newPassword, user.getPassword())) {
            throw new IllegalArgumentException(
                    "New password must be different from your current password");
        }

        user.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(user);
    }
    
 // Resets the password without requiring the current password.
 // This method is used only after successful OTP verification.
 @Override
 public void resetPassword(String email, String newPassword) {

     User user = userRepository.findByEmail(email)
             .orElseThrow(() -> new RuntimeException("User not found"));

     if (newPassword == null || newPassword.length() < 8) {
         throw new IllegalArgumentException(
                 "New password must contain at least 8 characters");
     }

     if (passwordEncoder.matches(newPassword, user.getPassword())) {
         throw new IllegalArgumentException(
                 "New password must be different from your current password");
     }

     user.setPassword(passwordEncoder.encode(newPassword));

     userRepository.save(user);
 }
}
