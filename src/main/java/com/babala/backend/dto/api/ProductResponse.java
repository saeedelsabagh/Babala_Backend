package com.babala.backend.dto.api;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.List;
import com.babala.backend.entity.*;
public record ProductResponse(
    Long id, Long categoryId, String name, String sku, String description, String unitName, BigDecimal price, BigDecimal quantity, boolean available, Long stockVersion, BigDecimal lowStockThreshold
) {}
