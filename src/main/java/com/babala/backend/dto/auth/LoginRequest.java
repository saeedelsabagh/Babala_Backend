package com.babala.backend.dto.auth;
import jakarta.validation.constraints.*;
public record LoginRequest(@NotBlank @Size(max=150) String identifier,@NotBlank @Size(max=200) String password) {}
