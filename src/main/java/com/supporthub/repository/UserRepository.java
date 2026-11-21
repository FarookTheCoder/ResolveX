package com.supporthub.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import com.supporthub.entity.User;
import com.supporthub.enums.Role;

public interface UserRepository extends JpaRepository<User, Long> 
{
	Optional<User> findByEmail(String email);
	boolean existsByEmail(String email);
	long countByRole(Role role);
}