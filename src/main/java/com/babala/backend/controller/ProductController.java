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
public class ProductController {
    private final ProductService products;
    @GetMapping("/merchant/products/low-stock") @PreAuthorize("hasRole('MERCHANT')")
    public PageResponse<ProductResponse> lowStock(@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size) { return products.lowStock(page,size); }
    @GetMapping("/merchants/{merchantId}/products") @PreAuthorize("hasAnyRole('CUSTOMER','MERCHANT')")
    public PageResponse<ProductResponse> list(@PathVariable Long merchantId,@RequestParam(defaultValue="") String query,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size) { return products.list(merchantId,query,page,size); }
    @PostMapping("/merchant/products") @PreAuthorize("hasRole('MERCHANT')") @ResponseStatus(HttpStatus.CREATED)
    public ProductResponse create(@Valid @RequestBody com.babala.backend.dto.product.CreateProductRequest request) { return products.create(request); }
    @PutMapping("/merchant/products/{id}") @PreAuthorize("hasRole('MERCHANT')")
    public ProductResponse update(@PathVariable Long id,@Valid @RequestBody UpdateProductRequest request) { return products.update(id,request); }
    @PutMapping("/merchant/products/{id}/stock") @PreAuthorize("hasRole('MERCHANT')")
    public StockResponse stock(@PathVariable Long id,@Valid @RequestBody UpdateStockRequest request) { return products.updateStock(id,request); }
    @GetMapping("/merchant/products/{id}/movements") @PreAuthorize("hasRole('MERCHANT')")
    public PageResponse<MovementResponse> movements(@PathVariable Long id,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size) { return products.movements(id,page,size); }

}
