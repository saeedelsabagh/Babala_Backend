package com.babala.backend.dto.api;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.List;
import com.babala.backend.entity.*;
public record ShipmentResponse(
    Long id, Long orderId, String orderNumber, String customerName, String trackingNumber, DeliveryStatus deliveryStatus, LocalDateTime shippedAt, LocalDateTime deliveredAt
) {}
