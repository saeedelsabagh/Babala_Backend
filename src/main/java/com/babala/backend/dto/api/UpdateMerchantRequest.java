package com.babala.backend.dto.api;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.List;
import com.babala.backend.entity.*;
public record UpdateMerchantRequest(
    @NotBlank @Size(max=150) String businessName, @NotBlank @Pattern(regexp="[+]?[0-9]{8,15}") @Size(max=20) String phone, @Size(max=100) String bankAccount, @Size(max=10000) String description, @NotBlank @Size(max=100) String governorate, @NotBlank @Size(max=100) String city, @NotBlank @Size(max=500) String street,
    @Size(max=150) String bankName, @Size(max=150) String accountHolder,
    @Size(max=34) @Pattern(regexp="[A-Z]{2}[A-Z0-9]{13,32}") String iban,
    @Size(max=150) String instapayAddress,
    @Size(max=20) @Pattern(regexp="[+]?[0-9]{8,15}") String vodafoneCash,
    @Size(max=100) String walletName,
    @Size(max=20) @Pattern(regexp="[+]?[0-9]{8,15}") String walletNumber,
    Boolean offersDelivery
) {}
