package com.babala.backend.dto.api;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.List;
import com.babala.backend.entity.*;
public record UpdateShipmentRequest(
    @Size(max=100) String trackingNumber, LocalDateTime estimatedDeliveryAt, @Size(max=2000) String notes
) {}
