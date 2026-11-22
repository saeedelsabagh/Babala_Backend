package com.babala.backend.dto.api;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.List;
import com.babala.backend.entity.*;
public record CustomerResponse(
    Long id, String fullName, String phone, String email, String backupPhone, boolean blocked, String notes, String type, String merchantCode
) {}
