package com.babala.backend.dto.api;
import jakarta.validation.constraints.*;
import com.babala.backend.entity.DeliveryRequestStatus;
public record DeliveryStatusRequest(@NotNull DeliveryRequestStatus status,@NotNull @PositiveOrZero Long version) {}
