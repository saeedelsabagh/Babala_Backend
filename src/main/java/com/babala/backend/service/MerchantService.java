package com.babala.backend.service;
import com.babala.backend.entity.*;
import com.babala.backend.repository.*;
import com.babala.backend.dto.api.*;
import com.babala.backend.exception.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.access.AccessDeniedException;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;

@Service @RequiredArgsConstructor @Transactional
public class MerchantService {
    private final MerchantRepository merchants;
    private final CurrentUserService current;
    private final MerchantSettingService settings;
    @Transactional(readOnly=true)
    public PageResponse<MerchantResponse> search(String query,int page,int size) {
        return PageResponse.from(merchants.findByActiveTrueAndDeletedAtIsNullAndBusinessNameStartingWith(Paging.query(query),Paging.of(page,size)).map(MerchantService::response));
    }
    @Transactional(readOnly=true)
    public MerchantResponse byCode(String code) {
        return response(merchants.findByMerchantCodeAndActiveTrueAndDeletedAtIsNull(code.trim().toUpperCase(Locale.ROOT))
            .orElseThrow(() -> new ResourceNotFoundException("Merchant not found")));
    }
    public Merchant active(Long id) {
        return merchants.findById(id).filter(m -> Boolean.TRUE.equals(m.getActive())&&m.getDeletedAt()==null)
            .orElseThrow(() -> new ResourceNotFoundException("Merchant not found"));
    }
    @Transactional(readOnly=true)
    public MerchantProfileResponse profile() {
        Merchant merchant=current.merchant();return new MerchantProfileResponse(response(merchant),merchant.getBankAccount(),settings.get(merchant.getId()));
    }
    public MerchantProfileResponse update(UpdateMerchantRequest request) {
        var merchant=current.merchant();merchant.setBusinessName(request.businessName().trim());merchant.setPhone(request.phone());
        merchant.setDescription(request.description());merchant.setBankAccount(request.bankAccount());merchant.setGovernorate(request.governorate());merchant.setCity(request.city());merchant.setStreet(request.street());
        return new MerchantProfileResponse(response(merchant),merchant.getBankAccount(),settings.get(merchant.getId()));
    }
    public static MerchantResponse response(Merchant merchant) {
        return new MerchantResponse(merchant.getId(),merchant.getMerchantCode(),merchant.getBusinessName(),merchant.getDescription(),merchant.getPhone(),merchant.getGovernorate(),merchant.getCity(),merchant.getStreet());
    }

}
