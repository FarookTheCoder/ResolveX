
package com.supporthub.controller;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.UUID;

import javax.imageio.ImageIO;

import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.supporthub.entity.User;
import com.supporthub.service.UserService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import lombok.RequiredArgsConstructor;

@Controller
@RequiredArgsConstructor
public class ProfileController {

    private final UserService userService;

    // Directory used to store profile photos.
    private static final String PROFILE_UPLOAD_DIRECTORY = "uploads/profiles";

    // Directory used to store background cover images.
    private static final String BACKGROUND_UPLOAD_DIRECTORY = "uploads/backgrounds";

    // Maximum allowed image size: 5 MB.
    private static final long MAX_FILE_SIZE = 5 * 1024 * 1024;

    // Display the profile page of the currently logged-in user.
    @GetMapping("/profile")
    public String viewProfile(
            Authentication authentication,
            Model model) {

        User user = userService.getUserByEmail(authentication.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));

        model.addAttribute("user", user);

        return "profile";
    }

    // Update the full name and skills of the logged-in user.
    @PostMapping("/profile/update")
    public String updateProfile(
            @RequestParam("fullName") String fullName,
            @RequestParam(value = "skills", required = false) String skills,
            Authentication authentication,
            RedirectAttributes redirectAttributes) {

        try {

            if (fullName == null || fullName.trim().isEmpty()) {
                redirectAttributes.addFlashAttribute(
                        "errorMessage",
                        "Full name cannot be empty.");

                return "redirect:/profile";
            }

            User user = userService.getUserByEmail(authentication.getName())
                    .orElseThrow(() -> new RuntimeException("User not found"));

            userService.updateProfile(
                    user.getId(),
                    fullName,
                    skills);

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Profile updated successfully!");

        } catch (IllegalArgumentException e) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    e.getMessage());
        }

        return "redirect:/profile";
    }

    // Change the password and automatically log out the user.
    @PostMapping("/profile/change-password")
    public String changePassword(
            @RequestParam("currentPassword") String currentPassword,
            @RequestParam("newPassword") String newPassword,
            @RequestParam("confirmPassword") String confirmPassword,
            Authentication authentication,
            HttpServletRequest request,
            HttpServletResponse response,
            RedirectAttributes redirectAttributes) {

        try {

            // Validate that all password fields are provided.
            if (currentPassword == null || currentPassword.isBlank()
                    || newPassword == null || newPassword.isBlank()
                    || confirmPassword == null || confirmPassword.isBlank()) {

                throw new IllegalArgumentException(
                        "All password fields are required.");
            }

            // Check whether the new password and confirmation match.
            if (!newPassword.equals(confirmPassword)) {
                throw new IllegalArgumentException(
                        "New password and confirmation password do not match.");
            }

            // Retrieve the currently logged-in user.
            User user = userService.getUserByEmail(authentication.getName())
                    .orElseThrow(() -> new RuntimeException("User not found"));

            // Verify the current password and save the new password.
            userService.changePassword(
                    user.getId(),
                    currentPassword,
                    newPassword);

            // Automatically log out the user after a successful password change.
            new SecurityContextLogoutHandler()
                    .logout(request, response, authentication);

            // Redirect to login with a password-change success indicator.
            return "redirect:/login?passwordChanged";

        } catch (IllegalArgumentException e) {

            // Keep the user logged in if password validation fails.
            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    e.getMessage());

            return "redirect:/profile";
        }
    }

    // Upload or replace the profile photo of the logged-in user.
    @PostMapping("/profile/upload")
    public String uploadProfileImage(
            @RequestParam("profileImage") MultipartFile file,
            Authentication authentication,
            RedirectAttributes redirectAttributes) {

        if (file.isEmpty()) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "Please select an image.");

            return "redirect:/profile";
        }

        if (file.getSize() > MAX_FILE_SIZE) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "Image size must not exceed 5 MB.");

            return "redirect:/profile";
        }

        try {

            // Determine the file extension from its content type.
            String extension = getImageExtension(file);

            if (extension == null) {
                redirectAttributes.addFlashAttribute(
                        "errorMessage",
                        "Only JPG, PNG and GIF images are allowed.");

                return "redirect:/profile";
            }

            // Verify that the uploaded content is actually an image.
            if (ImageIO.read(file.getInputStream()) == null) {
                redirectAttributes.addFlashAttribute(
                        "errorMessage",
                        "Invalid image file.");

                return "redirect:/profile";
            }

            User user = userService.getUserByEmail(authentication.getName())
                    .orElseThrow(() -> new RuntimeException("User not found"));

            // Create the profile photo upload directory if necessary.
            Path uploadPath = Paths.get(PROFILE_UPLOAD_DIRECTORY)
                    .toAbsolutePath().normalize();

            Files.createDirectories(uploadPath);

            // Generate a unique filename for the uploaded image.
            String fileName = UUID.randomUUID() + extension;

            Path destination = uploadPath.resolve(fileName).normalize();

            if (!destination.startsWith(uploadPath)) {
                throw new IOException("Invalid upload path");
            }

            // Save the new profile photo.
            file.transferTo(destination);

            // Delete the previous profile photo.
            deleteOldImage(
                    user.getProfileImagePath(),
                    PROFILE_UPLOAD_DIRECTORY);

            // Save the new image path in the database.
            String imagePath = "/uploads/profiles/" + fileName;

            userService.updateProfileImagePath(
                    user.getId(),
                    imagePath);

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Profile photo updated successfully!");

        } catch (IOException e) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "Unable to upload image. Please try again.");
        }

        return "redirect:/profile";
    }

    // Remove the profile photo of the logged-in user.
    @PostMapping("/profile/remove")
    public String removeProfileImage(
            Authentication authentication,
            RedirectAttributes redirectAttributes) {

        User user = userService.getUserByEmail(authentication.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));

        // Delete the stored profile photo.
        deleteOldImage(
                user.getProfileImagePath(),
                PROFILE_UPLOAD_DIRECTORY);

        // Clear the profile photo path in the database.
        userService.updateProfileImagePath(user.getId(), null);

        redirectAttributes.addFlashAttribute(
                "successMessage",
                "Profile photo removed successfully.");

        return "redirect:/profile";
    }

    // Upload or replace the background cover image of the logged-in user.
    @PostMapping("/profile/background/upload")
    public String uploadBackgroundImage(
            @RequestParam("backgroundImage") MultipartFile file,
            Authentication authentication,
            RedirectAttributes redirectAttributes) {

        if (file.isEmpty()) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "Please select a background image.");

            return "redirect:/profile";
        }

        if (file.getSize() > MAX_FILE_SIZE) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "Background image size must not exceed 5 MB.");

            return "redirect:/profile";
        }

        try {

            // Check the uploaded image format.
            String extension = getImageExtension(file);

            if (extension == null) {
                redirectAttributes.addFlashAttribute(
                        "errorMessage",
                        "Only JPG, PNG and GIF images are allowed.");

                return "redirect:/profile";
            }

            // Verify that the uploaded content is actually an image.
            if (ImageIO.read(file.getInputStream()) == null) {
                redirectAttributes.addFlashAttribute(
                        "errorMessage",
                        "Invalid background image.");

                return "redirect:/profile";
            }

            // Retrieve the currently logged-in user.
            User user = userService.getUserByEmail(authentication.getName())
                    .orElseThrow(() -> new RuntimeException("User not found"));

            // Create the background image directory if necessary.
            Path uploadPath = Paths.get(BACKGROUND_UPLOAD_DIRECTORY)
                    .toAbsolutePath().normalize();

            Files.createDirectories(uploadPath);

            // Generate a unique filename.
            String fileName = UUID.randomUUID() + extension;

            Path destination = uploadPath.resolve(fileName).normalize();

            if (!destination.startsWith(uploadPath)) {
                throw new IOException("Invalid upload path");
            }

            // Save the new background image.
            file.transferTo(destination);

            // Delete the previous background image.
            deleteOldImage(
                    user.getBackgroundImagePath(),
                    BACKGROUND_UPLOAD_DIRECTORY);

            // Store the new background image path in the database.
            String imagePath = "/uploads/backgrounds/" + fileName;

            userService.updateBackgroundImagePath(
                    user.getId(),
                    imagePath);

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Background image updated successfully!");

        } catch (IOException e) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "Unable to upload background image. Please try again.");
        }

        return "redirect:/profile";
    }

    // Remove the background cover image of the logged-in user.
    @PostMapping("/profile/background/remove")
    public String removeBackgroundImage(
            Authentication authentication,
            RedirectAttributes redirectAttributes) {

        User user = userService.getUserByEmail(authentication.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));

        // Delete the stored background image.
        deleteOldImage(
                user.getBackgroundImagePath(),
                BACKGROUND_UPLOAD_DIRECTORY);

        // Clear the background image path in the database.
        userService.updateBackgroundImagePath(user.getId(), null);

        redirectAttributes.addFlashAttribute(
                "successMessage",
                "Background image removed successfully.");

        return "redirect:/profile";
    }

    // Returns the supported image extension based on the uploaded content type.
    private String getImageExtension(MultipartFile file) {

        String contentType = file.getContentType();

        if ("image/jpeg".equalsIgnoreCase(contentType)) {
            return ".jpg";
        } else if ("image/png".equalsIgnoreCase(contentType)) {
            return ".png";
        } else if ("image/gif".equalsIgnoreCase(contentType)) {
            return ".gif";
        }

        return null;
    }

    // Safely deletes an old uploaded image from its storage directory.
    private void deleteOldImage(
            String imagePath,
            String uploadDirectory) {

        if (imagePath == null || imagePath.isBlank()) {
            return;
        }

        try {

            Path uploadPath = Paths.get(uploadDirectory)
                    .toAbsolutePath().normalize();

            // Extract the filename from the stored image path.
            String fileName = imagePath.substring(
                    imagePath.lastIndexOf('/') + 1);

            Path oldFile = uploadPath.resolve(fileName).normalize();

            // Ensure that the file belongs to the expected directory.
            if (oldFile.startsWith(uploadPath)) {
                Files.deleteIfExists(oldFile);
            }

        } catch (IOException | RuntimeException e) {

            // Do not interrupt profile updates if old-file cleanup fails.
        }
    }
}
