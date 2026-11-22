package com.babala.backend.dto.api;
import jakarta.validation.constraints.*;
public record UpdateAdminProfileRequest(
    @NotBlank @Size(max=150) String name,
    @NotBlank @Email @Size(max=150) String email,
    @Pattern(regexp="[+]?[0-9]{8,15}") @Size(max=20) String phone,
    @NotBlank @Size(max=72) String currentPassword,
    @Size(max=72) String newPassword
) {}
