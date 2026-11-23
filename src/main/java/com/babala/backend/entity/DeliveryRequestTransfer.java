package com.babala.backend.entity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.time.LocalDateTime;
import org.hibernate.annotations.CreationTimestamp;
@Entity @Table(name="delivery_request_transfers") @Getter @Setter
public class DeliveryRequestTransfer {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="delivery_request_id",nullable=false) private DeliveryRequest deliveryRequest;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="from_merchant_id",nullable=false) private Merchant fromMerchant;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="to_merchant_id",nullable=false) private Merchant toMerchant;
    @CreationTimestamp @Column(nullable=false,updatable=false) private LocalDateTime createdAt;
}
