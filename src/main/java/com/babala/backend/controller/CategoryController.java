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
public class CategoryController {
    private final CategoryService categories;
    private final MerchantService merchants;
    private final CurrentUserService current;
    @GetMapping("/merchants/{merchantId}/categories") @PreAuthorize("hasAnyRole('CUSTOMER','MERCHANT')")
    public PageResponse<CategoryResponse> list(@PathVariable Long merchantId,@RequestParam(defaultValue="") String query,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size) {
        merchants.active(merchantId);
        boolean owner=current.principal().isMerchant()&&merchantId.equals(current.principal().merchantId());
        return categories.list(merchantId,owner,query,page,size);
    }
    @PostMapping("/merchant/categories") @PreAuthorize("hasRole('MERCHANT')") @ResponseStatus(HttpStatus.CREATED)
    public CategoryResponse create(@Valid @RequestBody CategoryRequest request) { return categories.create(request); }
    @PutMapping("/merchant/categories/{id}") @PreAuthorize("hasRole('MERCHANT')")
    public CategoryResponse update(@PathVariable Long id,@Valid @RequestBody CategoryRequest request) { return categories.update(id,request); }

}
