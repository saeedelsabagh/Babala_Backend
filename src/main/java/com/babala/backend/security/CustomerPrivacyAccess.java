package com.babala.backend.security;
import com.babala.backend.service.CurrentUserService;
import com.babala.backend.repository.MerchantCustomerRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
@Component("customerPrivacy") @RequiredArgsConstructor
public class CustomerPrivacyAccess {
    private final CurrentUserService current;
    private final MerchantCustomerRepository links;
    public boolean canView(Long customerId) {
        var user=current.principal();
        if(user.isMerchant())return links.existsByMerchantIdAndCustomerId(user.merchantId(),customerId);
        return customerId.equals(user.customerId());
    }
}
