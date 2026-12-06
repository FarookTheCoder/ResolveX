
package com.supporthub.controller;

import com.supporthub.entity.User;
import com.supporthub.entity.UserInvitation;
import com.supporthub.enums.Role;
import com.supporthub.service.UserInvitationService;
import com.supporthub.service.UserService;
import com.supporthub.service.impl.InvitationEmailService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@Controller
@RequiredArgsConstructor
@Slf4j
public class UserInvitationController {

    private final UserInvitationService invitationService;
    private final UserService userService;
    private final InvitationEmailService invitationEmailService;

    // Generate an invitation link and send it by email
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    @PostMapping("/admin/users/invitations")
    public String createInvitation(
            @RequestParam String email,
            @RequestParam String role,
            Authentication authentication,
            RedirectAttributes redirectAttributes) {

        try {
            User currentUser = userService
                    .getUserByEmail(authentication.getName())
                    .orElseThrow(() ->
                            new IllegalArgumentException(
                                    "Logged-in user not found."));

            if (role == null || role.isBlank()) {
                throw new IllegalArgumentException("Please select a valid role.");
            }

            Role selectedRole;
            try {
                selectedRole = Role.valueOf(role);
            } catch (IllegalArgumentException e) {
                throw new IllegalArgumentException("Please select a valid role.");
            }

            UserInvitation invitation = invitationService.createInvitation(
                    email,
                    selectedRole,
                    currentUser.getId(),
                    currentUser.getRole()
            );

            String invitationLink = ServletUriComponentsBuilder
                    .fromCurrentContextPath()
                    .path("/invite/{token}")
                    .buildAndExpand(invitation.getToken())
                    .toUriString();

            // Keep the link available as a manual fallback
            redirectAttributes.addFlashAttribute(
                    "invitationLink", invitationLink);

            // Send invitation email to the entered email address
            invitationEmailService.sendInvitationEmail(
                    invitation.getEmail(),
                    invitation.getRole().name(),
                    invitationLink
            );

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Invitation email sent successfully to "
                    + invitation.getEmail()
                    + ". The link is valid for 24 hours.");

        } catch (IllegalArgumentException e) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage", e.getMessage());

        } catch (Exception e) {

            log.error("Failed to send invitation email", e);

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "Invitation was generated, but the email could not be sent. "
                    + "You can use the generated link manually.");
        }

        return "redirect:/admin/users";
    }

    // Display registration page using invitation token
    @GetMapping("/invite/{token}")
    public String showInvitationRegistration(
            @PathVariable String token,
            Model model) {

        try {
            UserInvitation invitation =
                    invitationService.getValidInvitation(token);

            model.addAttribute("invitation", invitation);
            model.addAttribute("token", token);

            return "invite-register";

        } catch (IllegalArgumentException e) {

            model.addAttribute("errorMessage", e.getMessage());

            return "invite-invalid";
        }
    }

    // Complete registration using invitation
    @PostMapping("/invite/{token}/complete")
    public String completeInvitationRegistration(
            @PathVariable String token,
            @RequestParam String fullName,
            @RequestParam String password,
            RedirectAttributes redirectAttributes) {

        try {
            invitationService.completeRegistration(
                    token, fullName, password);

            return "redirect:/login?invited";

        } catch (IllegalArgumentException e) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage", e.getMessage());

            return "redirect:/invite/" + token;
        }
    }
}
