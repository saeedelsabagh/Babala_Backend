package com.babala.backend.dto.auth;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import com.babala.backend.dto.api.AddressRequest;
public record RegisterRequest(
    @NotBlank @Email @Size(max=150) String email,
    @NotBlank @Size(min=8,max=72) String password,
    @NotBlank @Size(max=150) String fullName,
    @NotBlank @Pattern(regexp="[+]?[0-9]{8,15}") String phone,
    @Pattern(regexp="[+]?[0-9]{8,15}") String backupPhone,
    @NotNull @Valid AddressRequest address
) {}
