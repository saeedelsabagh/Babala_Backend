package com.babala.backend.dto.api;
import jakarta.validation.constraints.*;
public record CreateDeliveryRequest(
    @NotNull @Positive Long deliveryMerchantId,
    @NotBlank @Size(max=500) String destination,
    @Size(max=1000) String notes
) {}
