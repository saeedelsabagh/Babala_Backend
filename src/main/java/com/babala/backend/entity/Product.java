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
@Table(name="products")
public class Product {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="merchant_id",nullable=false) private Merchant merchant;
    @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="category_id") private Category category;
    @Column(nullable=false,length=150) private String name;
    @Column(length=60) private String sku;
    @Column(columnDefinition="TEXT") private String description;
    @Column(nullable=false,precision=12,scale=2) private BigDecimal price;
    @Column(nullable=false,length=30) private String unitName;
    @Column(nullable=false) private Boolean available=true;
    @Column(precision=12,scale=3) private BigDecimal lowStockThreshold;
    @CreationTimestamp @Column(nullable=false,updatable=false) private LocalDateTime createdAt;
    @UpdateTimestamp @Column(nullable=false) private LocalDateTime updatedAt;
}
