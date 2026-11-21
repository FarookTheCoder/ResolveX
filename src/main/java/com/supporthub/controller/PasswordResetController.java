
package com.supporthub.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.supporthub.service.PasswordResetService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Controller
@RequiredArgsConstructor
@Slf4j
public class PasswordResetController {

    private final PasswordResetService passwordResetService;

    // Displays the Forgot Password page.
    @GetMapping("/forgot-password")
    public String showForgotPasswordPage() {
        return "forgot-password";
    }

    // Sends an OTP to the email address entered by the user.
    @PostMapping("/send-otp")
    public String sendOtp(
            @RequestParam String email,
            RedirectAttributes redirectAttributes) {

        try {

            String message = passwordResetService.sendOtp(email);

            redirectAttributes.addFlashAttribute("message", message);
            redirectAttributes.addFlashAttribute("email", email);

            return "redirect:/verify-otp";

        } catch (Exception e) {

            // Log the actual exception for troubleshooting.
            log.error("Error while processing password reset OTP request for {}",
                    email, e);

            redirectAttributes.addFlashAttribute(
                    "error",
                    "Unable to process your request. Please try again later.");

            return "redirect:/forgot-password";
        }
    }

    // Displays the OTP verification and password reset page.
    @GetMapping("/verify-otp")
    public String showVerifyOtpPage() {
        return "verify-otp";
    }

    // Verifies the OTP and updates the user's password.
    @PostMapping("/reset-password")
    public String resetPassword(
            @RequestParam String email,
            @RequestParam String otp,
            @RequestParam String newPassword,
            RedirectAttributes redirectAttributes) {

        try {

            String message = passwordResetService.resetPassword(
                    email, otp, newPassword);

            redirectAttributes.addFlashAttribute("success", message);

            return "redirect:/login?passwordReset";

        } catch (IllegalArgumentException e) {

            log.warn("Password reset validation failed for {}: {}",
                    email, e.getMessage());

            redirectAttributes.addFlashAttribute("error", e.getMessage());
            redirectAttributes.addFlashAttribute("email", email);

            return "redirect:/verify-otp";

        } catch (Exception e) {

            log.error("Unexpected error while resetting password for {}",
                    email, e);

            redirectAttributes.addFlashAttribute(
                    "error",
                    "Unable to reset password. Please try again.");

            redirectAttributes.addFlashAttribute("email", email);

            return "redirect:/verify-otp";
        }
    }
}
