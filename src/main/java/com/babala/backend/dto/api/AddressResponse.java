package com.babala.backend.dto.api;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.List;
import com.babala.backend.entity.*;
public record AddressResponse(
    Long id, String addressName, String governorate, String city, String street, String floorNumber, String apartmentNumber, String additionalDetails, boolean defaultAddress
) {}
