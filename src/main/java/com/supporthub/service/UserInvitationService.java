
package com.supporthub.service;

import com.supporthub.entity.UserInvitation;
import com.supporthub.enums.Role;

public interface UserInvitationService {

    // Create an invitation for a new user
    UserInvitation createInvitation(
            String email, Role role, Long createdBy, Role inviterRole);

    // Find and validate an invitation token
    UserInvitation getValidInvitation(String token);

    // Complete registration using an invitation
    void completeRegistration(
            String token, String fullName, String password);
}
