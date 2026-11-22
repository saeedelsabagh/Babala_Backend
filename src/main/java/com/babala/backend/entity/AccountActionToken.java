package com.babala.backend.entity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.time.Instant;
@Entity @Table(name="account_action_tokens") @Getter @Setter
public class AccountActionToken {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="user_id",nullable=false) private User user;
 @Column(nullable=false,length=64,unique=true) private String tokenHash;
 @Column(nullable=false,length=20) private String purpose;
 @Column(nullable=false,length=150) private String email;
 @Column(nullable=false) private Instant expiresAt;
 @Column(nullable=false) private Instant createdAt;
 @Column(nullable=false) private int failedAttempts;
}
