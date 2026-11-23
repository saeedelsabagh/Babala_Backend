package com.babala.backend.printing;
import com.babala.backend.entity.*;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.time.Instant;
@Entity @Table(name="print_jobs",uniqueConstraints=@UniqueConstraint(columnNames={"merchant_id","source_type","source_id"})) @Getter @Setter
public class PrintJob {
 @Id @Column(length=36) private String id;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="merchant_id",nullable=false) private Merchant merchant;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="order_id",nullable=false) private Order order;
 @Column(nullable=false,length=16) private String sourceType;
 @Column(nullable=false) private Long sourceId;
 @Column(nullable=false,length=16) private String status="PENDING";
 @Column(length=36) private String deviceId;
 private Long deviceEpoch;
 @Column(length=36) private String lease;
 private Instant leaseExpiresAt;
 @Column(nullable=false) private Instant createdAt=Instant.now();
 @Column(nullable=false) private Instant nextAttemptAt=Instant.now();
 @Column(nullable=false) private int attempts;
 @Column(length=60) private String lastError;
 @Version @Column(nullable=false) private Long version;
}
