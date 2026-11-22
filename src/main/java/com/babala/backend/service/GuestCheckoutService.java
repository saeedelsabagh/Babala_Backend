package com.babala.backend.service;
import com.babala.backend.entity.*;
import com.babala.backend.repository.*;
import com.babala.backend.dto.order.CreateOrderRequest;
import com.babala.backend.exception.BusinessRuleException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service @RequiredArgsConstructor @Transactional
public class GuestCheckoutService {
    private final PublicStoreService stores;
    private final MerchantSettingService settings;
    private final CustomerRepository customers;
    private final OrderRepository orders;
    private final OrderService ordering;
    public record Request(@NotBlank @Size(min=2,max=150) String name,
        @NotBlank @Pattern(regexp="(?:01[0125][0-9]{8}|\\+[1-9][0-9]{7,14})") String phone,
        @NotBlank @Pattern(regexp="[a-fA-F0-9]{8}-[a-fA-F0-9]{4}-[a-fA-F0-9]{4}-[a-fA-F0-9]{4}-[a-fA-F0-9]{12}") String requestId,
        @NotNull @Valid CreateOrderRequest order) {}
    public record Receipt(String orderNumber,OrderStatus status) {}
    public Receipt create(String code,Request input) {
        if(input.name().trim().length()<2)throw new BusinessRuleException("Guest name is required");
        var store=stores.get(code);
        if(settings.get(store.id()).requiresLogin())throw new BusinessRuleException("This store requires login before ordering");
        if(!store.id().equals(input.order().merchantId())||input.order().customerId()!=null||input.order().shippingAddressId()!=null)throw new BusinessRuleException("Invalid guest order");
        var previous=orders.findByGuestRequestId(input.requestId());
        if(previous.isPresent()){
            if(!previous.get().getMerchant().getId().equals(store.id()))throw new BusinessRuleException("Invalid guest request");
            return new Receipt(previous.get().getOrderNumber(),previous.get().getStatus());
        }
        var customer=new Customer();customer.setFullName(input.name().trim());customer.setGuestPhone(input.phone());customers.saveAndFlush(customer);
        var order=ordering.createFor(input.order(),customer,null);order.setGuestRequestId(input.requestId());orders.flush();
        return new Receipt(order.getOrderNumber(),order.getStatus());
    }
}
