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
public class OrderController {
    private final OrderService orders;
    private final MerchantInboxService inbox;
    private final ReceiptPrintService receipts;
    @GetMapping("/merchant/orders/inbox") @PreAuthorize("hasRole('MERCHANT')")
    public PageResponse<MerchantInboxService.Entry> inbox(@RequestParam(defaultValue="") String query,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size,@RequestParam(defaultValue="false") boolean unprinted) { return inbox.list(query,page,size,unprinted); }
    public record PrintedReceipt(@jakarta.validation.constraints.Pattern(regexp="ORDER|DELIVERY") @jakarta.validation.constraints.NotNull String kind,@jakarta.validation.constraints.NotNull @jakarta.validation.constraints.Positive Long sourceId) {}
    @PostMapping("/merchant/orders/printed") @PreAuthorize("hasRole('MERCHANT')") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void printed(@Valid @RequestBody PrintedReceipt receipt){receipts.confirm(receipt.kind(),receipt.sourceId());}
    @GetMapping("/merchant/orders/new-count") @PreAuthorize("hasRole('MERCHANT')")
    public java.util.Map<String,Long> newCount() { return java.util.Map.of("count",orders.newCount()); }
    @PostMapping("/customer/orders") @PreAuthorize("hasRole('CUSTOMER')") @ResponseStatus(HttpStatus.CREATED)
    public OrderResponse create(@Valid @RequestBody com.babala.backend.dto.order.CreateOrderRequest request) { return orders.create(request); }
    @GetMapping("/customer/orders") @PreAuthorize("hasRole('CUSTOMER')")
    public PageResponse<OrderSummaryResponse> customerOrders(@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size) { return orders.customerList(page,size); }
    @GetMapping("/merchant/orders") @PreAuthorize("hasRole('MERCHANT')")
    public PageResponse<OrderSummaryResponse> merchantOrders(@RequestParam(defaultValue="") String query,@RequestParam(required=false) OrderStatus status,@RequestParam(defaultValue="ALL") OrderListView view,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size) { return orders.merchantList(query,status,view,page,size); }
    @GetMapping("/orders/{id}") @PreAuthorize("hasAnyRole('CUSTOMER','MERCHANT')")
    public OrderResponse get(@PathVariable Long id) { return orders.get(id); }
    @GetMapping("/orders/{id}/history") @PreAuthorize("hasAnyRole('CUSTOMER','MERCHANT')")
    public PageResponse<OrderHistoryResponse> history(@PathVariable Long id,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size) { return orders.history(id,page,size); }
    @PatchMapping("/merchant/orders/{id}/status") @PreAuthorize("hasRole('MERCHANT')")
    public OrderResponse status(@PathVariable Long id,@Valid @RequestBody UpdateOrderStatusRequest request) { return orders.changeStatus(id,request); }
    @PatchMapping("/merchant/orders/{id}/shipping-fee") @PreAuthorize("hasRole('MERCHANT')")
    public OrderResponse shippingFee(@PathVariable Long id,@Valid @RequestBody UpdateShippingFeeRequest request) { return orders.changeShippingFee(id,request); }
    @PostMapping("/customer/orders/{id}/cancel") @PreAuthorize("hasRole('CUSTOMER')")
    public OrderResponse cancel(@PathVariable Long id,@Valid @RequestBody CancelRequest request) { return orders.cancel(id,request.version()); }
    public record CancelRequest(@jakarta.validation.constraints.NotNull @jakarta.validation.constraints.PositiveOrZero Long version) {}

}
