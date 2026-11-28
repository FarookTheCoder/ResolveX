
package com.supporthub.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.supporthub.entity.UserInvitation;

public interface UserInvitationRepository
        extends JpaRepository<UserInvitation, Long> {

    Optional<UserInvitation> findByToken(String token);

    Optional<UserInvitation> findByEmailAndUsedFalse(String email);

    void deleteByEmailAndUsedFalse(String email);
}
