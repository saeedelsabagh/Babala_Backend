package com.babala.backend.controller;
import com.babala.backend.dto.api.*;
import com.babala.backend.service.*;
import com.babala.backend.entity.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;

@RestController @RequestMapping("/api") @RequiredArgsConstructor
public class MerchantController {
    private final MerchantService merchants;
    private final MerchantSettingService settings;
    private final CurrentUserService current;
    @GetMapping("/merchants/search") @PreAuthorize("hasAnyRole('CUSTOMER','MERCHANT')")
    public PageResponse<MerchantResponse> search(@RequestParam(defaultValue="") String query,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size) { return merchants.search(query,page,size); }
    @GetMapping("/merchants/code/{code}") @PreAuthorize("hasAnyRole('CUSTOMER','MERCHANT')")
    public MerchantResponse byCode(@PathVariable String code) { return merchants.byCode(code); }
    @GetMapping("/merchants/{id}") @PreAuthorize("hasAnyRole('CUSTOMER','MERCHANT')")
    public MerchantResponse byId(@PathVariable Long id) { return MerchantService.response(merchants.active(id)); }
    @GetMapping("/merchants/{id}/settings") @PreAuthorize("hasAnyRole('CUSTOMER','MERCHANT')")
    public SettingsResponse settings(@PathVariable Long id) { merchants.active(id);return settings.get(id); }
    @GetMapping("/merchant/me") @PreAuthorize("hasRole('MERCHANT')")
    public MerchantProfileResponse profile() { return merchants.profile(); }
    @PutMapping("/merchant/me") @PreAuthorize("hasRole('MERCHANT')")
    public MerchantProfileResponse update(@Valid @RequestBody UpdateMerchantRequest request) { return merchants.update(request); }
    @PutMapping("/merchant/settings") @PreAuthorize("hasRole('MERCHANT')")
    public SettingsResponse updateSettings(@Valid @RequestBody UpdateSettingsRequest request) { return settings.update(current.merchant().getId(),request); }

}
