package com.babala.backend.dto.api;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.List;
import com.babala.backend.entity.*;
public record UpdateOrderStatusRequest(
    @NotNull OrderStatus status, @NotNull @PositiveOrZero Long version, @Size(max=500) String notes
) {}
