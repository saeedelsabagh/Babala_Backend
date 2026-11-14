package com.babala.backend.controller;
import com.babala.backend.dto.api.*;
import com.babala.backend.service.*;
import com.babala.backend.entity.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;

@RestController @RequestMapping("/api/auth") @RequiredArgsConstructor
public class AuthController {
    private final AuthService auth;
    private final com.babala.backend.security.SessionCookie cookies;
    @GetMapping("/csrf")
    public java.util.Map<String,String> csrf(org.springframework.security.web.csrf.CsrfToken token) {
        return java.util.Map.of("token",token.getToken(),"headerName",token.getHeaderName());
    }
    @PostMapping("/register/customer") @ResponseStatus(HttpStatus.CREATED)
    public UserResponse registerCustomer(@Valid @RequestBody com.babala.backend.dto.auth.RegisterRequest request) { return auth.registerCustomer(request); }
    @PostMapping("/register/merchant") @ResponseStatus(HttpStatus.CREATED)
    public UserResponse registerMerchant(@Valid @RequestBody com.babala.backend.dto.merchant.CreateMerchantRequest request) { return auth.registerMerchant(request); }
    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody com.babala.backend.dto.auth.LoginRequest request,jakarta.servlet.http.HttpServletResponse response) {
        var result=auth.login(request);cookies.set(response,result.token(),result.response().expiresAt());return result.response();
    }
    @GetMapping("/me") @PreAuthorize("isAuthenticated()")
    public UserResponse me() { return auth.me(); }
    @PostMapping("/logout") @PreAuthorize("isAuthenticated()") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(jakarta.servlet.http.HttpServletRequest request,jakarta.servlet.http.HttpServletResponse response) {
        auth.logout((String)request.getAttribute("authSessionId"));cookies.clear(response);
        org.springframework.security.core.context.SecurityContextHolder.clearContext();
    }

}
