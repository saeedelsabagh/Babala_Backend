package com.babala.backend.dto.api;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.List;
import com.babala.backend.entity.*;
public record OrderItemResponse(
    Long id, Long productId, String productName, String unitName, BigDecimal quantity, BigDecimal unitPrice, BigDecimal lineTotal
) {}
