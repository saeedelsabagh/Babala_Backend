package com.babala.backend.service;
import com.babala.backend.security.UserPrincipal;
import com.babala.backend.entity.*;
import com.babala.backend.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
@Service @RequiredArgsConstructor
public class CurrentUserService {
    private final UserRepository users;
    private final MerchantRepository merchants;
    private final CustomerRepository customers;
    public UserPrincipal principal() {
        var authentication=SecurityContextHolder.getContext().getAuthentication();
        if(authentication==null||!(authentication.getPrincipal() instanceof UserPrincipal user))throw new AccessDeniedException("Please log in");
        return user;
    }
    public User user() { return users.findById(principal().id()).orElseThrow(() -> new AccessDeniedException("Account is not available")); }
    public Merchant merchant() {
        Long id=principal().merchantId();
        if(id==null)throw new AccessDeniedException("Merchant account required");
        return merchants.findById(id).filter(m -> Boolean.TRUE.equals(m.getActive())&&m.getDeletedAt()==null)
            .orElseThrow(() -> new AccessDeniedException("Merchant is not active"));
    }
    public Customer customer() {
        Long id=principal().customerId();
        if(id==null)throw new AccessDeniedException("Customer account required");
        return customers.findById(id).orElseThrow(() -> new AccessDeniedException("Customer profile is missing"));
    }
}
