package com.babala.backend.controller;
import com.babala.backend.service.*;
import com.babala.backend.dto.api.*;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController @RequestMapping("/api/public/stores") @RequiredArgsConstructor
public class PublicStoreController {
    private final PublicStoreService stores;
    private final ProductService products;
    private final GuestCheckoutService checkout;
    private final MerchantSettingService settings;
    @GetMapping public PageResponse<PublicStoreService.Store> search(@RequestParam(defaultValue="") String query,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size){return stores.search(query,page,size);}
    @GetMapping("/{code}/settings") public SettingsResponse settings(@PathVariable String code){return settings.get(stores.get(code).id());}
    @PostMapping("/{code}/orders") @org.springframework.web.bind.annotation.ResponseStatus(org.springframework.http.HttpStatus.CREATED)
    public GuestCheckoutService.Receipt create(@PathVariable String code,@jakarta.validation.Valid @RequestBody GuestCheckoutService.Request input){return checkout.create(code,input);}
    @GetMapping("/{code}")
    public PublicStoreService.Store store(@PathVariable String code) {return stores.get(code);}
    @GetMapping("/{code}/products")
    public PageResponse<ProductResponse> products(@PathVariable String code,@RequestParam(defaultValue="") String query,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size) {
        return products.publicList(stores.get(code).id(),query,page,size);
    }
}
