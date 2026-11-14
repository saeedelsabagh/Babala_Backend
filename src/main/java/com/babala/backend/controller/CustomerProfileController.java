package com.babala.backend.controller;
import com.babala.backend.dto.api.*;
import com.babala.backend.service.*;
import com.babala.backend.entity.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;

@RestController @RequestMapping("/api/customer") @RequiredArgsConstructor
@PreAuthorize("hasRole('CUSTOMER')")
public class CustomerProfileController {
    private final CustomerService customers;
    private final AddressService addresses;
    private final AuthService auth;
    @GetMapping("/me") public UserResponse me() { return auth.me(); }
    @PutMapping("/me") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void update(@Valid @RequestBody UpdateCustomerRequest request) { customers.updateMyProfile(request); }
    @GetMapping("/addresses")
    public PageResponse<AddressResponse> addresses(@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size) { return addresses.list(page,size); }
    @GetMapping("/addresses/default")
    public AddressResponse defaultAddress() { return addresses.defaultAddress(); }
    @PostMapping("/addresses") @ResponseStatus(HttpStatus.CREATED)
    public AddressResponse create(@Valid @RequestBody AddressRequest request) { return addresses.create(request); }
    @PatchMapping("/addresses/{id}/default") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void makeDefault(@PathVariable Long id) { addresses.makeDefault(id); }
    @DeleteMapping("/addresses/{id}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) { addresses.delete(id); }

}
