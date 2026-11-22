package com.babala.backend.controller;
import com.babala.backend.dto.api.*;
import com.babala.backend.service.*;
import com.babala.backend.entity.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;

@RestController @RequestMapping("/api/merchant/customers") @RequiredArgsConstructor
@PreAuthorize("hasRole('MERCHANT')")
public class CustomerController {
    private final CustomerService customers;
    private final OrderService orders;
    private final ComplaintService complaints;
    private final DeliveryRequestService delivery;
    @GetMapping("/business/{senderId}") public CustomerService.BusinessCustomerProfile business(@PathVariable Long senderId){return customers.businessProfile(senderId);}
    @GetMapping("/business/{senderId}/requests") public PageResponse<DeliveryRequestResponse> businessRequests(@PathVariable Long senderId,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size){return delivery.forBusinessCustomer(senderId,page,size);}
    @GetMapping
    public PageResponse<CustomerResponse> list(@RequestParam(defaultValue="") String query,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size) { return customers.list(query,page,size); }
    @GetMapping("/{id}") @PreAuthorize("hasRole('MERCHANT') and @customerPrivacy.canView(#id)")
    public CustomerProfileResponse profile(@PathVariable Long id) { return customers.profile(id); }
    @PutMapping("/{id}")
    public CustomerResponse notes(@PathVariable Long id,@Valid @RequestBody CustomerNoteRequest request) { return customers.updateNotes(id,request); }
    @GetMapping("/{id}/orders") @PreAuthorize("hasRole('MERCHANT') and @customerPrivacy.canView(#id)")
    public PageResponse<OrderSummaryResponse> orders(@PathVariable Long id,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size) { return orders.forCustomer(id,page,size); }
    @GetMapping("/{id}/complaints") @PreAuthorize("hasRole('MERCHANT') and @customerPrivacy.canView(#id)")
    public PageResponse<ComplaintResponse> complaints(@PathVariable Long id,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size) { return complaints.forCustomer(id,page,size); }

}
