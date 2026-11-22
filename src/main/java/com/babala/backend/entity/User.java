package com.babala.backend.entity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.time.LocalDateTime;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;


@Getter @Setter
@Entity
@Table(name="users")
public class User {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @Column(nullable=false, unique=true, length=150) private String email;
    @Column(unique=true,length=20) private String phone;
    @Column(length=20) private String backupPhone;
    @Column(length=150) private String displayName;
    @Column(nullable=false, length=255) private String password;
    @Column(name="is_active", nullable=false) private Boolean active=true;
    @Column(name="is_verified", nullable=false) private Boolean verified=false;
    private LocalDateTime lastLoginAt;
    @CreationTimestamp @Column(nullable=false,updatable=false) private LocalDateTime createdAt;
    @UpdateTimestamp @Column(nullable=false) private LocalDateTime updatedAt;
    private LocalDateTime deletedAt;
}
