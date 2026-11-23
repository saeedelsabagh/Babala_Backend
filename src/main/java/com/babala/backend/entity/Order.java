package com.babala.backend.entity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.time.LocalDateTime;
import java.math.BigDecimal;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;


@Getter @Setter
@Entity
@Table(name="orders")
public class Order {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @Column(nullable=false,unique=true,length=30) private String orderNumber;
    @Version @Column(nullable=false) private Long version;
    @Column(unique=true,length=36) private String guestRequestId;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="merchant_id",nullable=false) private Merchant merchant;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="customer_id",nullable=false) private Customer customer;
    @org.hibernate.annotations.JdbcTypeCode(org.hibernate.type.SqlTypes.VARCHAR) @Enumerated(EnumType.STRING) @Column(nullable=false,length=20) private FulfillmentType fulfillmentType;
    @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="shipping_address_id") private CustomerAddress shippingAddress;
    @Column(nullable=false,precision=12,scale=2) private BigDecimal subtotal;
    @Column(nullable=false,precision=12,scale=2) private BigDecimal discount;
    @Column(nullable=false,precision=12,scale=2) private BigDecimal totalAmount;
    @org.hibernate.annotations.JdbcTypeCode(org.hibernate.type.SqlTypes.VARCHAR) @Enumerated(EnumType.STRING) @Column(nullable=false,length=30) private OrderStatus status;
    @Column(columnDefinition="TEXT") private String customerNotes;
    @Column(length=40) private String tableNumber;
    @Column(nullable=false,precision=12,scale=2) private BigDecimal shippingFee=BigDecimal.ZERO;
    @CreationTimestamp @Column(nullable=false,updatable=false) private LocalDateTime createdAt;
    @UpdateTimestamp @Column(nullable=false) private LocalDateTime updatedAt;
}
