package com.babala.backend.dto.api;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
public record UpdateShippingFeeRequest(
    @NotNull @DecimalMin("0.00") @Digits(integer=10,fraction=2) BigDecimal shippingFee,
    @NotNull @PositiveOrZero Long version
) {}
