package com.babala.backend.dto.api;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.List;
import com.babala.backend.entity.*;
public record ComplaintResponse(
    Long id, Long merchantId, Long customerId, String customerName, String subject, String message, ComplaintStatus status, Long version, LocalDateTime createdAt
) {}
