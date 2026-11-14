package com.babala.backend.entity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.time.LocalDateTime;

import org.hibernate.annotations.CreationTimestamp;



@Getter @Setter
@Entity
@Table(name="merchant_customers", uniqueConstraints = @UniqueConstraint(columnNames = {"merchant_id", "customer_id"}))
public class MerchantCustomer {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="merchant_id",nullable=false) private Merchant merchant;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="customer_id",nullable=false) private Customer customer;
    @Column(nullable=false) private LocalDateTime firstOrderAt;
    @Column(nullable=false) private LocalDateTime lastOrderAt;
    @Column(nullable=false) private Boolean blocked=false;
    @Column(length=500) private String notes;
    @CreationTimestamp @Column(nullable=false,updatable=false) private LocalDateTime createdAt;
}
