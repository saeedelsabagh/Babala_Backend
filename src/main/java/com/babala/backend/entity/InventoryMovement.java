package com.babala.backend.entity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.time.LocalDateTime;
import java.math.BigDecimal;
import org.hibernate.annotations.CreationTimestamp;



@Getter @Setter
@Entity
@Table(name="inventory_movements")
public class InventoryMovement {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="merchant_stock_id",nullable=false) private MerchantStock merchantStock;
    @Column(nullable=false,precision=12,scale=3) private BigDecimal quantityChange;
    @org.hibernate.annotations.JdbcTypeCode(org.hibernate.type.SqlTypes.VARCHAR) @Enumerated(EnumType.STRING) @Column(nullable=false,length=30) private MovementType movementType;
    // Optional explicit source references; database constraints prevent cross-merchant links.
    @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="order_id") private Order order;
    @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="order_item_id") private OrderItem orderItem;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="merchant_id",nullable=false) private Merchant merchant;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="performed_by",nullable=false) private User performedBy;
    @Column(length=500) private String notes;
    @CreationTimestamp @Column(nullable=false,updatable=false) private LocalDateTime createdAt;
}
