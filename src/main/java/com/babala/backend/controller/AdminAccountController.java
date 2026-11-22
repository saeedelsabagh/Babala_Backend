package com.babala.backend.controller;
import com.babala.backend.dto.api.*;
import com.babala.backend.service.*;
import com.babala.backend.security.SessionCookie;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;

@RestController @RequestMapping("/api/admin") @RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")
public class AdminAccountController {
    private final AuthService auth;
    private final AdminAccountService accounts;
    private final SessionCookie cookies;
    @GetMapping("/profile") public UserResponse profile() {return auth.me();}
    @PutMapping("/profile") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void update(@Valid @RequestBody UpdateAdminProfileRequest input,jakarta.servlet.http.HttpServletResponse response) {
        accounts.update(input);cookies.clear(response);
        org.springframework.security.core.context.SecurityContextHolder.clearContext();
    }
}
