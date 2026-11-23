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
import org.springframework.cache.annotation.*;
@Service @RequiredArgsConstructor @Transactional
public class MerchantSettingService {
    private final MerchantSettingRepository settings;
    private final MerchantRepository merchants;
    private final org.springframework.context.ApplicationEventPublisher printEvents;
    @Cacheable(cacheNames="merchantSettings",key="#merchantId") @Transactional(readOnly=true)
    public SettingsResponse get(Long merchantId) {
        merchants.findById(merchantId).filter(m -> Boolean.TRUE.equals(m.getActive())&&m.getDeletedAt()==null)
            .orElseThrow(() -> new ResourceNotFoundException("Merchant not found"));
        return response(settings.findByMerchantId(merchantId).orElseThrow(() -> new ResourceNotFoundException("Settings not found")));
    }
    @CacheEvict(cacheNames="merchantSettings",key="#merchantId")
    public SettingsResponse update(Long merchantId,UpdateSettingsRequest request) {
        var setting=settings.findByMerchantId(merchantId).orElseThrow(() -> new ResourceNotFoundException("Settings not found"));
        if(request.autoPrintOrders()!=null){setting.setAutoPrintOrders(request.autoPrintOrders());printEvents.publishEvent(new com.babala.backend.printing.PrintContracts.Wake(merchantId));}
        if(request.shippingFee()!=null)setting.setShippingFee(request.shippingFee());
        if(request.requiresLogin()!=null)setting.setRequiresLogin(request.requiresLogin());
        setting.setAcceptsOrders(request.acceptsOrders());setting.setAllowsShipping(request.allowsShipping());setting.setAllowsPickup(request.allowsPickup());
        setting.setShowProductPrices(request.showProductPrices());setting.setShowProductQuantities(request.showProductQuantities());setting.setEstimatedPreparationMinutes(request.estimatedPreparationMinutes());
        return response(setting);
    }
    private SettingsResponse response(MerchantSetting setting) {
        return new SettingsResponse(setting.getAcceptsOrders(),setting.getAllowsShipping(),setting.getAllowsPickup(),setting.getShowProductPrices(),setting.getShowProductQuantities(),setting.getEstimatedPreparationMinutes(),Boolean.TRUE.equals(setting.getRequiresLogin()),setting.getShippingFee(),Boolean.TRUE.equals(setting.getAutoPrintOrders()));
    }
}
