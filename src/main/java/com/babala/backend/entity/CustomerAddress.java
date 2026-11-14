package com.babala.backend.entity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;






@Getter @Setter
@Entity
@Table(name="customer_addresses")
public class CustomerAddress {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="customer_id",nullable=false) private Customer customer;
    @Column(nullable=false,length=100) private String addressName;
    @Column(nullable=false,length=100) private String governorate;
    @Column(nullable=false,length=100) private String city;
    @Column(nullable=false,length=500) private String street;
    @Column(length=20) private String floorNumber;
    @Column(length=20) private String apartmentNumber;
    @Column(columnDefinition="TEXT") private String additionalDetails;
    @Column(nullable=false) private Boolean defaultAddress=false;
}
