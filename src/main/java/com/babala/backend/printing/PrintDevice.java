package com.babala.backend.printing;
import com.babala.backend.entity.Merchant;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.time.Instant;
@Entity @Table(name="print_devices") @Getter @Setter
public class PrintDevice {
 @Id @Column(length=36) private String id;
 @OneToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="merchant_id",nullable=false,unique=true) private Merchant merchant;
 @Column(nullable=false,length=120) private String name;
 @Column(nullable=false,length=64,unique=true) private String accessHash;
 @Column(nullable=false,length=64,unique=true) private String refreshHash;
 @Column(length=64) private String previousRefreshHash;
 @Column(length=36) private String refreshRequestId;
 @Column(nullable=false,length=64) private String credentialStamp;
 @Column(nullable=false) private Instant accessExpiresAt;
 @Column(nullable=false) private Instant refreshExpiresAt;
 @Column(nullable=false) private long epoch;
 @Column(nullable=false) private boolean revoked;
 @Version @Column(nullable=false) private Long version;
}
