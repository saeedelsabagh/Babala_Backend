package com.babala.backend.dto.api;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.List;
import com.babala.backend.entity.*;
public record OrderHistoryResponse(
    Long id, OrderStatus oldStatus, OrderStatus newStatus, String notes, LocalDateTime createdAt
) {}
