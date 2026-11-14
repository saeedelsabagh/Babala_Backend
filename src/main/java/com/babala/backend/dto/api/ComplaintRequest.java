package com.babala.backend.dto.api;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.List;
import com.babala.backend.entity.*;
public record ComplaintRequest(
    @NotNull @Positive Long merchantId, @Positive Long customerId, @NotBlank @Size(max=150) String subject, @NotBlank @Size(max=2000) String message
) {}
