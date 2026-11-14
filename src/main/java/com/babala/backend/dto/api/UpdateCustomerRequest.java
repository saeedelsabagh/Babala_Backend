package com.babala.backend.dto.api;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.List;
import com.babala.backend.entity.*;
public record UpdateCustomerRequest(
    @NotBlank @Size(max=150) String fullName, @Pattern(regexp="[+]?[0-9]{8,15}") @Size(max=20) String backupPhone
) {}
