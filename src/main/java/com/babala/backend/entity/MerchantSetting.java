package com.babala.backend.entity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.time.LocalDateTime;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;


@Getter @Setter
@Entity
@Table(name="merchant_settings")
public class MerchantSetting {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @OneToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="merchant_id",nullable=false,unique=true) private Merchant merchant;
    @Column(nullable=false) private Boolean acceptsOrders=true;
    @Column(nullable=false) private Boolean allowsShipping=true;
    @Column(nullable=false) private Boolean allowsPickup=true;
    @Column(nullable=false) private Boolean showProductPrices=true;
    @Column(nullable=false) private Boolean showProductQuantities=true;
    @Column(nullable=false) private Boolean requiresLogin=false;
    @Column(nullable=false,precision=12,scale=2) private java.math.BigDecimal shippingFee=java.math.BigDecimal.ZERO;
    @Column(nullable=false) private Boolean autoPrintOrders=false;
    private Integer estimatedPreparationMinutes;
    @CreationTimestamp @Column(nullable=false,updatable=false) private LocalDateTime createdAt;
    @UpdateTimestamp @Column(nullable=false) private LocalDateTime updatedAt;
}
