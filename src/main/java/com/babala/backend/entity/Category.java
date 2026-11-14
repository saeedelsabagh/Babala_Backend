package com.babala.backend.entity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.time.LocalDateTime;

import org.hibernate.annotations.CreationTimestamp;



@Getter @Setter
@Entity
@Table(name="categories")
public class Category {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="merchant_id",nullable=false) private Merchant merchant;
    @Column(nullable=false,length=100) private String name;
    @Column(columnDefinition="TEXT") private String description;
    @Column(nullable=false) private Boolean active=true;
    @CreationTimestamp @Column(nullable=false,updatable=false) private LocalDateTime createdAt;
}
