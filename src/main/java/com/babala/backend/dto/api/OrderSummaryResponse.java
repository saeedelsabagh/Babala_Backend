package com.babala.backend.dto.api;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.List;
import com.babala.backend.entity.*;
public record OrderSummaryResponse(
    Long id, String orderNumber, Long merchantId, Long customerId, String customerName, String phone, FulfillmentType fulfillmentType, OrderStatus status, BigDecimal totalAmount, Long version, LocalDateTime createdAt, String tableNumber
) {}
