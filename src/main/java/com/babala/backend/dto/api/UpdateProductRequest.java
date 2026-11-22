package com.babala.backend.dto.api;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.List;
import com.babala.backend.entity.*;
public record UpdateProductRequest(
    @NotBlank @Size(max=150) String name, @Size(max=60) String sku, @NotBlank @Size(max=30) String unitName, @NotNull @DecimalMin("0") @Digits(integer=10,fraction=2) BigDecimal price, @Positive Long categoryId, @Size(max=10000) String description, @NotNull Boolean available,
    @DecimalMin("0") @Digits(integer=9,fraction=3) BigDecimal lowStockThreshold
) {}
