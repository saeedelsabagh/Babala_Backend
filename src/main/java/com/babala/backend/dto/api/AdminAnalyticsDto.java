package com.babala.backend.dto.api;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;
public final class AdminAnalyticsDto {
 private AdminAnalyticsDto() {}
 public record Account(Long id,String name,String email,String phone,String role,String type,Long profileId,boolean active,LocalDateTime createdAt) {}
 public record Totals(long orderCount,long cancelledOrderCount,BigDecimal totalAmount,BigDecimal minAmount,BigDecimal maxAmount,long partnerCount) {}
 public record Customer(Long id,Long userId,String name,String email,String phone,String backupPhone,boolean active,boolean emailVerified,LocalDateTime createdAt,LocalDateTime lastLoginAt,Totals statistics) {}
 public record Merchant(Long id,Long userId,String name,String code,String email,String phone,String accountPhone,String backupPhone,String address,boolean offersDelivery,boolean active,boolean emailVerified,LocalDateTime createdAt,LocalDateTime lastLoginAt,Totals statistics,long productCount,long deliveryOrderCount,String ownerName,String description,Map<String,String> paymentAccounts) {}
 public record Partner(Long id,String name,String code,Totals statistics) {}
 public record Order(Long id,String orderNumber,Long merchantId,String merchantName,Long customerId,String customerName,String phone,String fulfillmentType,String status,BigDecimal totalAmount,LocalDateTime createdAt) {}
 public record Overview(long userCount,long administratorCount,long customerCount,long merchantCount,long deliveryOfficeCount,long productCount,long orderCount,long deliveryRequestCount,long complaintCount,BigDecimal sales,Map<String,Long> ordersByStatus,Map<String,Long> complaintsByStatus) {}
}
