package com.babala.backend.entity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.time.LocalDateTime;
import java.math.BigDecimal;

import org.hibernate.annotations.UpdateTimestamp;


@Getter @Setter
@Entity
@Table(name="merchant_stock", uniqueConstraints = @UniqueConstraint(columnNames = {"merchant_id", "product_id"}))
public class MerchantStock {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="merchant_id",nullable=false) private Merchant merchant;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="product_id",nullable=false) private Product product;
    @Column(nullable=false,precision=12,scale=3) private BigDecimal quantity;
    @Version @Column(nullable=false) private Long version;
    @UpdateTimestamp @Column(nullable=false) private LocalDateTime updatedAt;
}
