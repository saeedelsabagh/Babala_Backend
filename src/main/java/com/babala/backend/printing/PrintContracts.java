package com.babala.backend.printing;
import jakarta.validation.constraints.*;
import java.time.Instant;
import java.math.BigDecimal;
import java.util.List;
public final class PrintContracts {
 private PrintContracts(){}
 public record Registration(@NotBlank @Size(max=120) String name){}
 public record Refresh(@NotBlank @Size(max=150) String refreshToken,@NotBlank @Pattern(regexp="[a-fA-F0-9-]{36}") String requestId){}
 public record Lease(@NotBlank @Size(max=36) String lease){}
 public record Result(@NotBlank @Size(max=36) String lease,@NotBlank @Pattern(regexp="SPOOLED|FAILED|UNCERTAIN") String status,@Pattern(regexp="[A-Z_]{1,60}") String errorCode){}
 public record Tokens(String deviceId,String merchantName,String accessToken,String refreshToken,Instant accessExpiresAt,Instant refreshExpiresAt){}
 public record Job(String id,String orderNumber,String sourceType,String status,String lease,Instant nextAttemptAt,String lastError){}
 public record Sync(boolean enabled,List<Job> jobs,List<Job> uncertain){}
 public record Line(String name,String unit,BigDecimal quantity,BigDecimal unitPrice,BigDecimal total){}
 public record Receipt(String jobId,String orderNumber,String merchantName,String sourceStoreName,String fulfillmentType,String tableNumber,String customerName,String phone,String address,String pickupAddress,String notes,BigDecimal subtotal,BigDecimal discount,BigDecimal shippingFee,BigDecimal total,Long orderVersion,Instant preparedAt,List<Line> items){}
 public record Claim(Job job,Receipt receipt){}
 public record Wake(Long merchant){}
 public record Device(String id,Long merchant,long epoch,String accessHash,Instant expiresAt){}
}
