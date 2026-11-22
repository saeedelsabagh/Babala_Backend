package com.babala.backend.service;
import com.babala.backend.dto.api.*;
import com.babala.backend.repository.*;
import com.babala.backend.security.PasswordPolicy;
import com.babala.backend.exception.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.crypto.password.PasswordEncoder;
import java.util.Locale;

@Service @RequiredArgsConstructor @Transactional
public class AdminAccountService {
    private final UserRepository users;
    private final AuthSessionRepository sessions;
    private final CurrentUserService current;
    private final PasswordEncoder encoder;
    private final PasswordPolicy passwords;
    private final AccountActionTokenRepository tokens;
    public void update(UpdateAdminProfileRequest input) {
        var user=users.lockById(current.principal().id()).orElseThrow();
        if(input.currentPassword().getBytes(java.nio.charset.StandardCharsets.UTF_8).length>72||!encoder.matches(input.currentPassword(),user.getPassword()))
            throw new BusinessRuleException("Current password is incorrect");
        String email=input.email().trim().toLowerCase(Locale.ROOT);
        String phone=input.phone()==null?null:input.phone().trim();
        if(users.findByEmail(email).filter(other->!other.getId().equals(user.getId())).isPresent()
            ||phone!=null&&users.findByPhone(phone).filter(other->!other.getId().equals(user.getId())).isPresent())throw new ConflictException("Email or phone is already registered");
        if(input.newPassword()!=null&&!input.newPassword().isEmpty()) {passwords.validate(input.newPassword());user.setPassword(encoder.encode(input.newPassword()));}
        if(!user.getEmail().equals(email))user.setVerified(false);
        tokens.deleteForUser(user.getId());
        user.setDisplayName(input.name().trim());user.setEmail(email);user.setPhone(phone);
        users.flush();sessions.revokeForUser(user.getId());
    }
}
