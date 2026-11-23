package com.babala.backend.dto.api;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.List;
import com.babala.backend.entity.*;
public record SettingsResponse(
    boolean acceptsOrders, boolean allowsShipping, boolean allowsPickup, boolean showProductPrices, boolean showProductQuantities, Integer estimatedPreparationMinutes, boolean requiresLogin, BigDecimal shippingFee, boolean autoPrintOrders
) {}
