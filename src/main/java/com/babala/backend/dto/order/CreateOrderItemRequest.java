package com.babala.backend.dto.order;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
public record CreateOrderItemRequest(
 @NotNull @Positive Long productId,
 @NotNull @DecimalMin(value="0.001") @Digits(integer=9,fraction=3) BigDecimal quantity
) {}
