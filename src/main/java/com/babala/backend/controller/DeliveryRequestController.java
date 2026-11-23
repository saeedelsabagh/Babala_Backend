package com.babala.backend.controller;
import com.babala.backend.dto.api.*;
import com.babala.backend.service.DeliveryRequestService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.http.HttpStatus;

@RestController @RequestMapping("/api/merchant") @RequiredArgsConstructor @PreAuthorize("hasRole('MERCHANT')")
public class DeliveryRequestController {
    private final DeliveryRequestService delivery;
    @PostMapping("/delivery-requests/{id}/forward")
    public DeliveryRequestResponse forward(@PathVariable Long id,@Valid @RequestBody ForwardDeliveryRequest input) { return delivery.forward(id,input); }
    @GetMapping("/delivery-offices")
    public PageResponse<MerchantResponse> offices(@RequestParam(defaultValue="") String query,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size) { return delivery.offices(query,page,size); }
    @GetMapping("/delivery-requests")
    public PageResponse<DeliveryRequestResponse> incoming(@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size) { return delivery.incoming(page,size); }
    @GetMapping("/delivery-requests/pending-count")
    public java.util.Map<String,Long> pending() { return java.util.Map.of("count",delivery.pendingCount()); }
    @GetMapping("/orders/{orderId}/delivery-requests")
    public PageResponse<DeliveryRequestResponse> forOrder(@PathVariable Long orderId,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size) { return delivery.forOrder(orderId,page,size); }
    @PostMapping("/orders/{orderId}/delivery-requests") @ResponseStatus(HttpStatus.CREATED)
    public DeliveryRequestResponse create(@PathVariable Long orderId,@Valid @RequestBody CreateDeliveryRequest input) { return delivery.create(orderId,input); }
    @PatchMapping("/delivery-requests/{id}/status")
    public DeliveryRequestResponse status(@PathVariable Long id,@Valid @RequestBody DeliveryStatusRequest input) { return delivery.status(id,input); }
}
