package com.babala.backend.dto.api;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.List;
import com.babala.backend.entity.*;
public record MerchantProfileResponse(
    MerchantResponse merchant, String bankAccount, SettingsResponse settings,
    String bankName, String accountHolder, String iban, String instapayAddress,
    String vodafoneCash, String walletName, String walletNumber
) {}
