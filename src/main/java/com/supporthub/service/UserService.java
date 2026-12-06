
package com.supporthub.service;

import java.util.List;
import java.util.Optional;

import com.supporthub.entity.User;

public interface UserService {

    // Registers a new user in the system.
    User registerUser(User user);

    // Creates a new admin account.
    User createAdmin(String fullName, String email, String password, String skills);

    // Retrieves a user using their unique ID.
    Optional<User> getUserById(Long id);

    // Retrieves a user using their email address.
    Optional<User> getUserByEmail(String email);

    // Retrieves all users registered in the system.
    List<User> getAllUsers();

    // Deletes a user account using the user's ID.
    void deleteUser(Long id);

    // Activates or deactivates a user account.
    void updateUserStatus(Long id, boolean active);

    // Changes the role assigned to a user.
    void updateUserRole(Long id, com.supporthub.enums.Role role);

    // Updates the stored path of a user's profile photo.
    void updateProfileImagePath(Long id, String imagePath);

    // Updates the stored path of a user's background cover image.
    void updateBackgroundImagePath(Long id, String imagePath);

    // Updates the editable personal details of a user.
    void updateProfile(Long id, String fullName, String skills);
    // Changes the user's password after verifying the current password.
    void changePassword(Long id, String currentPassword, String newPassword);
 // Resets the user's password after successful OTP verification.
    void resetPassword(String email, String newPassword);
}
