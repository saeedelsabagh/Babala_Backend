package com.babala.backend.dto.merchant;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.List;
import com.babala.backend.entity.*;
public record CreateMerchantRequest(
    @NotNull @Valid com.babala.backend.dto.auth.RegisterRequest account, @NotBlank @Size(max=150) String businessName, @Size(max=10000) String description
) {}
