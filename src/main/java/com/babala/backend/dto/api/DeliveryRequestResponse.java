package com.babala.backend.dto.api;
import java.time.LocalDateTime;
import com.babala.backend.entity.DeliveryRequestStatus;
public record DeliveryRequestResponse(
    Long id,Long orderId,String orderNumber,Long senderMerchantId,String senderName,String senderPhone,String pickupAddress,
    Long deliveryMerchantId,String deliveryName,String deliveryPhone,
    String customerName,String customerPhone,String destination,String notes,
    DeliveryRequestStatus status,Long version,LocalDateTime createdAt, java.math.BigDecimal collectionAmount,String forwardedByName
) {}
