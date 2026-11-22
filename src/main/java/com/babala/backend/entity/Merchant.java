package com.babala.backend.entity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.time.LocalDateTime;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;


@Getter @Setter
@Entity
@Table(name="merchants")
public class Merchant {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @OneToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="user_id",nullable=false,unique=true) private User user;
    @Column(nullable=false,unique=true,length=30) private String merchantCode;
    @Column(nullable=false,length=150) private String businessName;
    @Column(columnDefinition="TEXT") private String description;
    @Column(length=100) private String bankAccount;
    @Column(length=150) private String bankName;
    @Column(length=150) private String accountHolder;
    @Column(length=34) private String iban;
    @Column(length=150) private String instapayAddress;
    @Column(length=20) private String vodafoneCash;
    @Column(length=100) private String walletName;
    @Column(length=20) private String walletNumber;
    @Column(nullable=false) private Boolean offersDelivery=false;
    @Column(length=20) private String phone;
    @Column(nullable=false,length=100) private String governorate;
    @Column(nullable=false,length=100) private String city;
    @Column(nullable=false,length=500) private String street;
    @Column(length=20) private String floorNumber;
    @Column(length=20) private String apartmentNumber;
    @Column(columnDefinition="TEXT") private String additionalDetails;
    @Column(name="is_active",nullable=false) private Boolean active=true;
    @CreationTimestamp @Column(nullable=false,updatable=false) private LocalDateTime createdAt;
    @UpdateTimestamp @Column(nullable=false) private LocalDateTime updatedAt;
    private LocalDateTime deletedAt;
}
