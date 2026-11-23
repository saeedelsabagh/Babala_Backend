package com.babala.backend.dto.api;
import jakarta.validation.constraints.*;
public record ForwardDeliveryRequest(
    @NotNull @Positive Long deliveryMerchantId,
    @NotBlank @Size(max=500) String destination,
    @Size(max=1000) String notes,
    @NotNull @PositiveOrZero Long version
) {}
