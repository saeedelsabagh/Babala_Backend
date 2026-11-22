package com.babala.backend.dto.api;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.List;
import com.babala.backend.entity.*;
public record UserResponse(
    Long id, String email, String phone, String backupPhone, String role, String name, Long merchantId, Long customerId, String merchantCode, boolean emailVerified
) {}
