package com.supporthub.service.impl;

import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class InvitationEmailService {

    private final JavaMailSender mailSender;

    public void sendInvitationEmail(
            String email, String role, String invitationLink) {

        SimpleMailMessage mail = new SimpleMailMessage();

        mail.setTo(email);
        mail.setSubject("ResolveX - Account Invitation");

        mail.setText(
                "Hello,\n\n"
                + "You have been invited to join ResolveX.\n\n"
                + "Your assigned role is: "
                + role.replace("_", " ")
                + "\n\n"
                + "Click the link below to create your account:\n\n"
                + invitationLink
                + "\n\n"
                + "This invitation link is valid for 24 hours "
                + "and can only be used once.\n\n"
                + "If you were not expecting this invitation, "
                + "please ignore this email.\n\n"
                + "Regards,\n"
                + "ResolveX Team"
        );

        mailSender.send(mail);

        log.info("Invitation email sent successfully to {}", email);
    }
}