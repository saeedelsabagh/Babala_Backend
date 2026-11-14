package com.babala.backend.entity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;




@Getter @Setter
@Entity
@Table(name="order_items")
public class OrderItem {
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="merchant_id",nullable=false) private Merchant merchant;
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="order_id",nullable=false) private Order order;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="product_id",nullable=false) private Product product;
    @Column(nullable=false,length=150) private String productName;
    @Column(nullable=false,length=30) private String unitName;
    @Column(nullable=false,precision=12,scale=2) private BigDecimal unitPrice;
    @Column(nullable=false,precision=12,scale=3) private BigDecimal quantity;
    @Column(nullable=false,precision=12,scale=2) private BigDecimal discount;
    @Column(nullable=false,precision=12,scale=2) private BigDecimal lineTotal;
}
