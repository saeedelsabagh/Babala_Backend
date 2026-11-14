package com.babala.backend.dto.api;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.List;
import com.babala.backend.entity.*;
public record AddressRequest(
    @NotBlank @Size(max=100) String addressName,
    @NotBlank @Size(max=100) String governorate, @NotBlank @Size(max=100) String city,
    @NotBlank @Size(max=500) String street, @Size(max=20) String floorNumber,
    @Size(max=20) String apartmentNumber, @Size(max=2000) String additionalDetails
) {}
