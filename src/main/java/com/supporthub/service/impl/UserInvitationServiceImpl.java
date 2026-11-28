
package com.supporthub.service.impl;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.supporthub.entity.User;
import com.supporthub.entity.UserInvitation;
import com.supporthub.enums.Role;
import com.supporthub.repository.UserInvitationRepository;
import com.supporthub.repository.UserRepository;
import com.supporthub.service.UserInvitationService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class UserInvitationServiceImpl implements UserInvitationService {

    private final UserInvitationRepository invitationRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private static final int TOKEN_BYTES = 32;
    private static final int INVITATION_EXPIRY_HOURS = 24;

    @Override
    @Transactional
    public UserInvitation createInvitation(
            String email, Role role, Long createdBy, Role inviterRole) {

        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException("Email is required.");
        }

        email = email.trim().toLowerCase();

        if (userRepository.existsByEmail(email)) {
            throw new IllegalArgumentException(
                    "An account already exists with this email.");
        }

        // ADMIN can invite Employees and Support Agents.
        // SUPER_ADMIN can additionally invite Admins.
        boolean allowed =
                role == Role.EMPLOYEE || role == Role.SUPPORT_AGENT
                || (inviterRole == Role.SUPER_ADMIN && role == Role.ADMIN);

        if (!allowed || role == Role.SUPER_ADMIN) {
            throw new IllegalArgumentException(
                    "You are not allowed to invite this role.");
        }

        if (inviterRole != Role.ADMIN && inviterRole != Role.SUPER_ADMIN) {
            throw new IllegalArgumentException(
                    "Only Admins and Super Admins can send invitations.");
        }

        invitationRepository.deleteByEmailAndUsedFalse(email);

        byte[] tokenBytes = new byte[TOKEN_BYTES];
        SECURE_RANDOM.nextBytes(tokenBytes);

        String token = Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(tokenBytes);

        UserInvitation invitation = new UserInvitation();
        invitation.setEmail(email);
        invitation.setRole(role);
        invitation.setToken(token);
        invitation.setCreatedBy(createdBy);
        invitation.setExpiresAt(
                LocalDateTime.now().plusHours(INVITATION_EXPIRY_HOURS));
        invitation.setUsed(false);

        return invitationRepository.save(invitation);
    }

    @Override
    public UserInvitation getValidInvitation(String token) {

        UserInvitation invitation = invitationRepository.findByToken(token)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Invalid invitation link."));

        if (invitation.isUsed()) {
            throw new IllegalArgumentException(
                    "This invitation has already been used.");
        }

        if (!invitation.getExpiresAt().isAfter(LocalDateTime.now())) {
            throw new IllegalArgumentException(
                    "This invitation has expired.");
        }

        return invitation;
    }

    @Override
    @Transactional
    public void completeRegistration(
            String token, String fullName, String password) {

        UserInvitation invitation = getValidInvitation(token);

        if (fullName == null || fullName.isBlank()) {
            throw new IllegalArgumentException("Full name is required.");
        }

        if (password == null || password.length() < 8) {
            throw new IllegalArgumentException(
                    "Password must contain at least 8 characters.");
        }

        if (userRepository.existsByEmail(invitation.getEmail())) {
            throw new IllegalArgumentException(
                    "An account already exists with this email.");
        }

        User user = new User();
        user.setFullName(fullName.trim());
        user.setEmail(invitation.getEmail());
        user.setPassword(passwordEncoder.encode(password));
        user.setRole(invitation.getRole());
        user.setActive(true);

        userRepository.save(user);

        invitation.setUsed(true);
        invitationRepository.save(invitation);
    }
}
