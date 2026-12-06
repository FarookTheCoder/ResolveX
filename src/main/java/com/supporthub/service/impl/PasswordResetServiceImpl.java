
package com.supporthub.service.impl;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Optional;

import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.supporthub.entity.PasswordResetOtp;
import com.supporthub.entity.User;
import com.supporthub.repository.PasswordResetOtpRepository;
import com.supporthub.service.PasswordResetService;
import com.supporthub.service.UserService;
import com.supporthub.validation.PasswordRules;
import com.supporthub.validation.UserInputRules;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class PasswordResetServiceImpl implements PasswordResetService {

    private final PasswordResetOtpRepository otpRepository;
    private final UserService userService;
    private final PasswordEncoder passwordEncoder;
    private final JavaMailSender mailSender;

    private static final SecureRandom RANDOM = new SecureRandom();

    private static final int OTP_EXPIRY_MINUTES = 5;
    private static final int MAX_ATTEMPTS = 5;
    private static final int RESEND_COOLDOWN_SECONDS = 60;

    // Generates a secure OTP and sends it to the registered email.
    @Override
    public String sendOtp(String email) {

        String message = "If an account exists with this email, "
                + "an OTP will be sent.";

        if (email == null || email.isBlank()) {
            return message;
        }

        String normalizedEmail;

        try {
            normalizedEmail = UserInputRules.normalizeEmail(email);
        } catch (IllegalArgumentException e) {
            return message;
        }

        Optional<User> user = userService.getUserByEmail(normalizedEmail);

        // Do not reveal whether an email is registered.
        if (user.isEmpty()) {
            return message;
        }

        Optional<PasswordResetOtp> existingOtp =
                otpRepository.findByEmail(normalizedEmail);

        // Prevent repeated OTP requests within 60 seconds.
        if (existingOtp.isPresent()) {

            PasswordResetOtp previousOtp = existingOtp.get();

            if (previousOtp.getCreatedAt() != null
                    && previousOtp.getCreatedAt()
                            .plusSeconds(RESEND_COOLDOWN_SECONDS)
                            .isAfter(LocalDateTime.now())) {

                return message;
            }
        }

        // Generate a random six-digit OTP.
        String otp = String.format("%06d",
                RANDOM.nextInt(1_000_000));

        // Remove the previous OTP before creating a new one.
        otpRepository.deleteByEmail(normalizedEmail);

        PasswordResetOtp resetOtp = new PasswordResetOtp();

        resetOtp.setEmail(normalizedEmail);
        resetOtp.setOtpHash(passwordEncoder.encode(otp));
        resetOtp.setExpiresAt(
                LocalDateTime.now().plusMinutes(OTP_EXPIRY_MINUTES));
        resetOtp.setAttempts(0);
        resetOtp.setUsed(false);

        otpRepository.save(resetOtp);

        // Prepare the OTP email.
        SimpleMailMessage mail = new SimpleMailMessage();

        mail.setTo(normalizedEmail);
        mail.setSubject("ResolveX - Password Reset OTP");

        mail.setText(
                "Hello,\n\n"
                + "We received a request to reset your ResolveX password.\n\n"
                + "Your OTP is: " + otp + "\n\n"
                + "This OTP is valid for 5 minutes.\n"
                + "You have a maximum of 5 verification attempts.\n\n"
                + "If you did not request this password reset, "
                + "please ignore this email.\n\n"
                + "Regards,\nResolveX Team"
        );

        try {

            mailSender.send(mail);

            log.info(
                    "Password reset OTP email submitted successfully for {}",
                    normalizedEmail);

        } catch (Exception e) {

            log.error(
                    "Failed to send password reset OTP to {}",
                    normalizedEmail,
                    e);

            // Remove the OTP if email sending fails.
            otpRepository.deleteByEmail(normalizedEmail);

            throw new RuntimeException(
                    "Unable to send OTP email. Please try again.", e);
        }

        return message;
    }

    // Verifies the OTP and resets the user's password.
    @Override
    public String resetPassword(
            String email,
            String otp,
            String newPassword) {

        if (email == null || email.isBlank()
                || otp == null || otp.isBlank()) {

            throw new IllegalArgumentException(
                    "Email and OTP are required");
        }

        PasswordRules.validate(newPassword);
        String normalizedEmail = UserInputRules.normalizeEmail(email);

        PasswordResetOtp resetOtp =
                otpRepository.findByEmail(normalizedEmail)
                        .orElseThrow(() -> new IllegalArgumentException(
                                "Invalid or expired OTP"));

        // Check whether the OTP has already been used.
        if (resetOtp.isUsed()) {

            throw new IllegalArgumentException(
                    "This OTP has already been used");
        }

        // Check OTP expiry.
        if (!resetOtp.getExpiresAt().isAfter(LocalDateTime.now())) {

            otpRepository.deleteByEmail(normalizedEmail);

            throw new IllegalArgumentException(
                    "OTP has expired. Please request a new OTP.");
        }

        // Check maximum incorrect attempts.
        if (resetOtp.getAttempts() >= MAX_ATTEMPTS) {

            resetOtp.setUsed(true);
            otpRepository.save(resetOtp);

            throw new IllegalArgumentException(
                    "Maximum OTP attempts exceeded. Request a new OTP.");
        }

        // Verify the entered OTP against its BCrypt hash.
        if (!passwordEncoder.matches(otp, resetOtp.getOtpHash())) {

            resetOtp.setAttempts(resetOtp.getAttempts() + 1);

            if (resetOtp.getAttempts() >= MAX_ATTEMPTS) {
                resetOtp.setUsed(true);
            }

            otpRepository.save(resetOtp);

            throw new IllegalArgumentException(
                    "Incorrect OTP. Please try again.");
        }

        // Update the password using the existing UserService.
        userService.resetPassword(normalizedEmail, newPassword);

        // Invalidate the OTP after successful password reset.
        otpRepository.deleteByEmail(normalizedEmail);

        log.info(
                "Password reset completed successfully for {}",
                normalizedEmail);

        return "Password reset successfully";
    }
}
