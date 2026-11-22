package com.babala.backend.controller;
import com.babala.backend.service.*;
import com.babala.backend.security.SessionCookie;
import lombok.RequiredArgsConstructor;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;
@RestController @RequestMapping("/api/auth") @RequiredArgsConstructor
public class AccountRecoveryController {
 private final AccountMailDispatcher dispatcher;
 private final SessionCookie cookies;
 private final AccountCodeService codes;
 public record ResetCodeRequest(@NotBlank @Email @Size(max=150) String email,@NotBlank @Pattern(regexp="[0-9]{8}") String code,@NotBlank @Size(min=8,max=72) String password) {}
 @PostMapping("/forgot-password-code") @ResponseStatus(HttpStatus.ACCEPTED)
 public void forgotCode(@Valid @RequestBody EmailRequest input){dispatcher.request(input.email());}
 @PostMapping("/reset-password-code") @ResponseStatus(HttpStatus.NO_CONTENT)
 public void resetCode(@Valid @RequestBody ResetCodeRequest input,jakarta.servlet.http.HttpServletResponse response){codes.reset(input.email().trim().toLowerCase(java.util.Locale.ROOT),input.code(),input.password());cookies.clear(response);org.springframework.security.core.context.SecurityContextHolder.clearContext();}
 public record EmailRequest(@NotBlank @Email @Size(max=150) String email) {}
}
