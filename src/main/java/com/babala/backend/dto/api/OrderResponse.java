package com.babala.backend.dto.api;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.List;
import com.babala.backend.entity.*;
public record OrderResponse(
    OrderSummaryResponse order, String shippingAddress, String customerNotes, BigDecimal subtotal, BigDecimal discount, List<OrderItemResponse> items, String deliveryAddress, BigDecimal shippingFee
) {}
