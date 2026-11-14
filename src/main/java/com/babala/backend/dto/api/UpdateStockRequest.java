package com.babala.backend.dto.api;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.List;
import com.babala.backend.entity.*;
public record UpdateStockRequest(
    @NotNull @DecimalMin("0") @Digits(integer=9,fraction=3) BigDecimal quantity, @NotNull @PositiveOrZero Long version, @Size(max=500) String notes
) {}
