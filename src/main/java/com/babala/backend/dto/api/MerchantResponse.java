package com.babala.backend.dto.api;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.List;
import com.babala.backend.entity.*;
public record MerchantResponse(
    Long id, String merchantCode, String businessName, String description, String phone, String governorate, String city, String street, boolean offersDelivery
) {}
