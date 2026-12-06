
package com.supporthub.entity;

import java.time.LocalDateTime;

import com.supporthub.enums.Role;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

@Entity
@Table(name = "users")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String fullName;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(nullable = false)
    private String password;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Role role;

    @Column(length = 1000)
    private String skills;

    @Column(nullable = false)
    private boolean active = true;

    private LocalDateTime createdAt;

    // User profile picture path
    @Column(length = 500)
    private String profileImagePath;
    //user background picture path
    @Column(length = 500)
    private String backgroundImagePath;
    
    
    
    

    @PrePersist
    public void onCreate() {
        createdAt = LocalDateTime.now();
    }
}
