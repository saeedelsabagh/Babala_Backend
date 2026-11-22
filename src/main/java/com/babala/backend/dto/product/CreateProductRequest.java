package com.babala.backend.dto.product;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
public record CreateProductRequest(
    @NotBlank @Size(max=150) String name,
    @NotBlank @Size(max=30) String unitName,
    @NotNull @DecimalMin("0") @Digits(integer=10,fraction=2) BigDecimal price,
    @Positive Long categoryId,
    @Size(max=10000) String description,
    @Size(max=60) String sku,
    @DecimalMin("0") @Digits(integer=9,fraction=3) BigDecimal initialQuantity,
    @DecimalMin("0") @Digits(integer=9,fraction=3) BigDecimal lowStockThreshold
) {
    public CreateProductRequest(String name,String unitName,BigDecimal price,Long categoryId,String description) {
        this(name,unitName,price,categoryId,description,null,BigDecimal.ZERO,null);
    }
}
