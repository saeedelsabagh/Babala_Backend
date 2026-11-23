package com.babala.backend.entity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.time.LocalDateTime;
@Entity @Table(name="receipt_prints") @Getter @Setter
public class ReceiptPrint {
 @Id @Column(length=100) private String id;
 @Column(nullable=false) private Long merchantId;
 @Column(nullable=false,length=16) private String kind;
 @Column(nullable=false) private Long sourceId;
 @Column(nullable=false) private LocalDateTime confirmedAt=LocalDateTime.now();
}
