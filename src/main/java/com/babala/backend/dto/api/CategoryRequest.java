package com.babala.backend.dto.api;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.List;
import com.babala.backend.entity.*;
public record CategoryRequest(
    @NotBlank @Size(max=100) String name, @Size(max=10000) String description, @NotNull Boolean active
) {}
