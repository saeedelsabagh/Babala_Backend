package com.babala.backend.entity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.time.LocalDateTime;

import org.hibernate.annotations.CreationTimestamp;



@Getter @Setter
@Entity
@Table(name="notifications")
public class Notification {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="user_id",nullable=false) private User user;
    @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="order_id") private Order order;
    @Column(nullable=false,length=150) private String title;
    @Column(nullable=false,columnDefinition="TEXT") private String message;
    @Column(name="`read`",nullable=false) private Boolean read=false;
    @CreationTimestamp @Column(nullable=false,updatable=false) private LocalDateTime createdAt;
}
