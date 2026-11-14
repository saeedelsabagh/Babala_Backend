package com.babala.backend.entity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;






@Getter @Setter
@Entity
@Table(name="order_shipping_details")
public class OrderShippingDetail {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @OneToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="order_id",nullable=false,unique=true) private Order order;
    @Column(nullable=false,length=150) private String recipientName;
    @Column(nullable=false,length=20) private String recipientPhone;
    @Column(nullable=false,length=100) private String governorate;
    @Column(nullable=false,length=100) private String city;
    @Column(nullable=false,length=500) private String street;
    @Column(length=20) private String floorNumber;
    @Column(length=20) private String apartmentNumber;
    @Column(columnDefinition="TEXT") private String additionalDetails;
}
