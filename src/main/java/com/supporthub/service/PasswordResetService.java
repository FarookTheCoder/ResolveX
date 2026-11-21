package com.supporthub.service;

public interface PasswordResetService {

    // Generates an OTP and sends it to the user's registered email.
    String sendOtp(String email);

    // Verifies the OTP and updates the user's password.
    String resetPassword(String email, String otp, String newPassword);
}