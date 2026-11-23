package com.babala.backend.dto.api;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.List;
import com.babala.backend.entity.*;
public record UpdateSettingsRequest(
    @NotNull Boolean acceptsOrders, @NotNull Boolean allowsShipping, @NotNull Boolean allowsPickup, @NotNull Boolean showProductPrices, @NotNull Boolean showProductQuantities, @PositiveOrZero Integer estimatedPreparationMinutes, Boolean requiresLogin, @DecimalMin("0.00") @Digits(integer=10,fraction=2) BigDecimal shippingFee, Boolean autoPrintOrders
) {}
