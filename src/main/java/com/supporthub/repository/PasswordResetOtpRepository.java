package com.supporthub.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.supporthub.entity.PasswordResetOtp;

@Repository
public interface PasswordResetOtpRepository
        extends JpaRepository<PasswordResetOtp, Long> {

    // Finds the OTP record using the user's email.
    Optional<PasswordResetOtp> findByEmail(String email);

    // Deletes the previous OTP record before generating a new one.
    @Transactional
    void deleteByEmail(String email);
}