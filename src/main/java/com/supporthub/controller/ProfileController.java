
package com.supporthub.controller;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Iterator;
import java.util.UUID;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;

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

    // Maximum allowed image dimensions.
    private static final int MAX_IMAGE_WIDTH = 6000;
    private static final int MAX_IMAGE_HEIGHT = 6000;
    private static final long MAX_IMAGE_PIXELS = 25_000_000L;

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

            if (currentPassword == null || currentPassword.isBlank()
                    || newPassword == null || newPassword.isBlank()
                    || confirmPassword == null || confirmPassword.isBlank()) {

                throw new IllegalArgumentException(
                        "All password fields are required.");
            }

            if (!newPassword.equals(confirmPassword)) {
                throw new IllegalArgumentException(
                        "New password and confirmation password do not match.");
            }

            User user = userService.getUserByEmail(authentication.getName())
                    .orElseThrow(() -> new RuntimeException("User not found"));

            userService.changePassword(
                    user.getId(),
                    currentPassword,
                    newPassword);

            new SecurityContextLogoutHandler()
                    .logout(request, response, authentication);

            return "redirect:/login?passwordChanged";

        } catch (IllegalArgumentException e) {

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

            String extension = getImageExtension(file);

            if (extension == null) {
                redirectAttributes.addFlashAttribute(
                        "errorMessage",
                        "Only JPG, PNG and GIF images are allowed.");

                return "redirect:/profile";
            }

            String validationError = validateImageDimensions(file);

            if (validationError != null) {
                redirectAttributes.addFlashAttribute(
                        "errorMessage",
                        validationError);

                return "redirect:/profile";
            }

            User user = userService.getUserByEmail(authentication.getName())
                    .orElseThrow(() -> new RuntimeException("User not found"));

            Path uploadPath = Paths.get(PROFILE_UPLOAD_DIRECTORY)
                    .toAbsolutePath().normalize();

            Files.createDirectories(uploadPath);

            String fileName = UUID.randomUUID() + extension;

            Path destination = uploadPath.resolve(fileName).normalize();

            if (!destination.startsWith(uploadPath)) {
                throw new IOException("Invalid upload path");
            }

            file.transferTo(destination);

            deleteOldImage(
                    user.getProfileImagePath(),
                    PROFILE_UPLOAD_DIRECTORY);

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

        deleteOldImage(
                user.getProfileImagePath(),
                PROFILE_UPLOAD_DIRECTORY);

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

            String extension = getImageExtension(file);

            if (extension == null) {
                redirectAttributes.addFlashAttribute(
                        "errorMessage",
                        "Only JPG, PNG and GIF images are allowed.");

                return "redirect:/profile";
            }

            String validationError = validateImageDimensions(file);

            if (validationError != null) {
                redirectAttributes.addFlashAttribute(
                        "errorMessage",
                        validationError);

                return "redirect:/profile";
            }

            User user = userService.getUserByEmail(authentication.getName())
                    .orElseThrow(() -> new RuntimeException("User not found"));

            Path uploadPath = Paths.get(BACKGROUND_UPLOAD_DIRECTORY)
                    .toAbsolutePath().normalize();

            Files.createDirectories(uploadPath);

            String fileName = UUID.randomUUID() + extension;

            Path destination = uploadPath.resolve(fileName).normalize();

            if (!destination.startsWith(uploadPath)) {
                throw new IOException("Invalid upload path");
            }

            file.transferTo(destination);

            deleteOldImage(
                    user.getBackgroundImagePath(),
                    BACKGROUND_UPLOAD_DIRECTORY);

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

        deleteOldImage(
                user.getBackgroundImagePath(),
                BACKGROUND_UPLOAD_DIRECTORY);

        userService.updateBackgroundImagePath(user.getId(), null);

        redirectAttributes.addFlashAttribute(
                "successMessage",
                "Background image removed successfully.");

        return "redirect:/profile";
    }

    // Validate actual image format and dimensions before saving.
    private String validateImageDimensions(MultipartFile file)
            throws IOException {

        try (ImageInputStream imageInputStream =
                     ImageIO.createImageInputStream(file.getInputStream())) {

            if (imageInputStream == null) {
                return "Invalid image file.";
            }

            Iterator<ImageReader> readers =
                    ImageIO.getImageReaders(imageInputStream);

            if (!readers.hasNext()) {
                return "Invalid or unsupported image file.";
            }

            ImageReader reader = readers.next();

            try {

                reader.setInput(imageInputStream);

                int width = reader.getWidth(0);
                int height = reader.getHeight(0);

                if (width <= 0 || height <= 0) {
                    return "Invalid image dimensions.";
                }

                if (width > MAX_IMAGE_WIDTH
                        || height > MAX_IMAGE_HEIGHT) {

                    return "Image dimensions must not exceed "
                            + MAX_IMAGE_WIDTH + " x "
                            + MAX_IMAGE_HEIGHT + " pixels.";
                }

                long totalPixels = (long) width * height;

                if (totalPixels > MAX_IMAGE_PIXELS) {
                    return "Image must not contain more than "
                            + MAX_IMAGE_PIXELS + " pixels.";
                }

                // Verify that the image can actually be decoded.
                if (reader.read(0) == null) {
                    return "Invalid image file.";
                }

            } finally {
                reader.dispose();
            }
        }

        return null;
    }

    // Returns the supported image extension based on the actual image format.
    private String getImageExtension(MultipartFile file) throws IOException {

        try (ImageInputStream imageInputStream =
                     ImageIO.createImageInputStream(file.getInputStream())) {

            if (imageInputStream == null) {
                return null;
            }

            Iterator<ImageReader> readers =
                    ImageIO.getImageReaders(imageInputStream);

            if (!readers.hasNext()) {
                return null;
            }

            ImageReader reader = readers.next();

            try {

                reader.setInput(imageInputStream);

                String format = reader.getFormatName();

                if ("JPEG".equalsIgnoreCase(format)
                        || "JPG".equalsIgnoreCase(format)) {
                    return ".jpg";
                }

                if ("PNG".equalsIgnoreCase(format)) {
                    return ".png";
                }

                if ("GIF".equalsIgnoreCase(format)) {
                    return ".gif";
                }

                return null;

            } finally {
                reader.dispose();
            }
        }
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

            String fileName = imagePath.substring(
                    imagePath.lastIndexOf('/') + 1);

            Path oldFile = uploadPath.resolve(fileName).normalize();

            if (oldFile.startsWith(uploadPath)) {
                Files.deleteIfExists(oldFile);
            }

        } catch (IOException | RuntimeException e) {

            // Do not interrupt profile updates if old-file cleanup fails.
        }
    }
}
