package com.babala.backend.service;
import com.babala.backend.entity.*;
import com.babala.backend.repository.*;
import com.babala.backend.dto.api.*;
import com.babala.backend.exception.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.access.AccessDeniedException;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;

@Service @RequiredArgsConstructor @Transactional
public class AuthService {
    private final UserRepository users;
    private final CustomerRepository customers;
    private final MerchantRepository merchants;
    private final MerchantSettingRepository settings;
    private final RoleRepository roles;
    private final UserRoleRepository userRoles;
    private final AuthSessionRepository sessions;
    private final AddressService addresses;
    private final com.babala.backend.security.PasswordPolicy passwords;
    private final org.springframework.security.crypto.password.PasswordEncoder encoder;
    private final org.springframework.security.authentication.AuthenticationManager authenticationManager;
    private final com.babala.backend.security.CustomUserDetailsService details;
    private final com.babala.backend.security.JwtService jwt;
    private final CurrentUserService current;
    public UserResponse registerCustomer(com.babala.backend.dto.auth.RegisterRequest request) {
        User user=createUser(request,"CUSTOMER");
        var customer=new Customer();customer.setUser(user);customer.setFullName(request.fullName().trim());customers.save(customer);
        addresses.createFor(customer,request.address(),true);
        return response(details.loadById(user.getId()));
    }
    public UserResponse registerMerchant(com.babala.backend.dto.merchant.CreateMerchantRequest request) {
        var account=request.account();User user=createUser(account,"MERCHANT");
        var merchant=new Merchant();merchant.setUser(user);
        String code;
        do { code="B-"+UUID.randomUUID().toString().replace("-", "").substring(0,8).toUpperCase(Locale.ROOT); } while(merchants.existsByMerchantCode(code));
        merchant.setMerchantCode(code);
        merchant.setBusinessName(request.businessName().trim());merchant.setPhone(account.phone());merchant.setDescription(request.description());
        merchant.setGovernorate(account.address().governorate());merchant.setCity(account.address().city());merchant.setStreet(account.address().street());
        merchant.setFloorNumber(account.address().floorNumber());merchant.setApartmentNumber(account.address().apartmentNumber());merchant.setAdditionalDetails(account.address().additionalDetails());merchants.save(merchant);
        var setting=new MerchantSetting();setting.setMerchant(merchant);settings.save(setting);
        return response(details.loadById(user.getId()));
    }
    private User createUser(com.babala.backend.dto.auth.RegisterRequest request,String roleName) {
        passwords.validate(request.password());
        if(users.existsByEmail(request.email().trim().toLowerCase(Locale.ROOT))||users.existsByPhone(request.phone()))throw new ConflictException("Email or phone is already registered");
        var user=new User();user.setDisplayName(request.fullName().trim());user.setEmail(request.email().trim().toLowerCase(Locale.ROOT));user.setPhone(request.phone());user.setBackupPhone(request.backupPhone());
        user.setPassword(encoder.encode(request.password()));users.save(user);
        var role=roles.findByName(roleName).orElseThrow(() -> new IllegalStateException("Required role is missing"));
        var link=new UserRole();link.setUser(user);link.setRole(role);userRoles.saveAndFlush(link);
        return user;
    }
    public LoginResult login(com.babala.backend.dto.auth.LoginRequest request) {
        if(request.password().getBytes(java.nio.charset.StandardCharsets.UTF_8).length>72)
            throw new org.springframework.security.authentication.BadCredentialsException("Invalid login credentials");
        var authentication=authenticationManager.authenticate(new org.springframework.security.authentication.UsernamePasswordAuthenticationToken(request.identifier(),request.password()));
        var principal=(com.babala.backend.security.UserPrincipal)authentication.getPrincipal();
        User user=users.lockById(principal.id()).orElseThrow();
        if(!user.getPassword().equals(principal.password()))throw new org.springframework.security.authentication.BadCredentialsException("Invalid login credentials");
        user.setLastLoginAt(LocalDateTime.now());
        sessions.deleteExpired(Instant.now());
        var session=new AuthSession();session.setId(UUID.randomUUID().toString());session.setUser(user);session.setExpiresAt(jwt.expiresAt());sessions.save(session);
        return new LoginResult(jwt.create(user.getId(),session.getId(),session.getExpiresAt()),new AuthResponse(response(principal),session.getExpiresAt()));
    }
    public void logout(String sessionId) { if(sessionId!=null)sessions.deleteById(sessionId); }
    @Transactional(readOnly=true)
    public UserResponse me() { return response(current.principal()); }
    private UserResponse response(com.babala.backend.security.UserPrincipal principal) {
        User user=users.findById(principal.id()).orElseThrow();
        if(principal.isAdmin())return new UserResponse(user.getId(),user.getEmail(),user.getPhone(),user.getBackupPhone(),principal.roles().contains("SUPER_ADMIN")?"SUPER_ADMIN":"ADMIN",user.getDisplayName(),null,null,null,Boolean.TRUE.equals(user.getVerified()));
        if(principal.isMerchant()) {
            Merchant merchant=merchants.findById(principal.merchantId()).orElseThrow();
            return new UserResponse(user.getId(),user.getEmail(),user.getPhone(),user.getBackupPhone(),"MERCHANT",merchant.getBusinessName(),merchant.getId(),null,merchant.getMerchantCode(),Boolean.TRUE.equals(user.getVerified()));
        }
        Customer customer=customers.findById(principal.customerId()).orElseThrow();
        return new UserResponse(user.getId(),user.getEmail(),user.getPhone(),user.getBackupPhone(),"CUSTOMER",customer.getFullName(),null,customer.getId(),null,Boolean.TRUE.equals(user.getVerified()));
    }
    public record LoginResult(String token,AuthResponse response) {}

}
