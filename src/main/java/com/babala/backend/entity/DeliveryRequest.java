package com.babala.backend.entity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.time.LocalDateTime;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

@Entity @Table(name="delivery_requests") @Getter @Setter
public class DeliveryRequest {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="order_id",nullable=false) private Order order;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="delivery_merchant_id",nullable=false) private Merchant deliveryMerchant;
    @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="forwarded_by_merchant_id") private Merchant forwardedByMerchant;
    @Column(nullable=false,length=500) private String destination;
    @Column(length=1000) private String notes;
    @Enumerated(EnumType.STRING) @org.hibernate.annotations.JdbcTypeCode(org.hibernate.type.SqlTypes.VARCHAR)
    @Column(nullable=false,length=20) private DeliveryRequestStatus status=DeliveryRequestStatus.PENDING;
    @Version @Column(nullable=false) private Long version;
    @CreationTimestamp @Column(nullable=false,updatable=false) private LocalDateTime createdAt;
    @UpdateTimestamp @Column(nullable=false) private LocalDateTime updatedAt;
}
