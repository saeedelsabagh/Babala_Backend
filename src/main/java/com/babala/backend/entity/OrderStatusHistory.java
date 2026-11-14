package com.babala.backend.entity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.time.LocalDateTime;

import org.hibernate.annotations.CreationTimestamp;



@Getter @Setter
@Entity
@Table(name="order_status_history")
public class OrderStatusHistory {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="order_id",nullable=false) private Order order;
    @org.hibernate.annotations.JdbcTypeCode(org.hibernate.type.SqlTypes.VARCHAR) @Enumerated(EnumType.STRING) @Column(length=30) private OrderStatus oldStatus;
    @org.hibernate.annotations.JdbcTypeCode(org.hibernate.type.SqlTypes.VARCHAR) @Enumerated(EnumType.STRING) @Column(nullable=false,length=30) private OrderStatus newStatus;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="changed_by",nullable=false) private User changedBy;
    @Column(length=500) private String notes;
    @CreationTimestamp @Column(nullable=false,updatable=false) private LocalDateTime createdAt;
}
