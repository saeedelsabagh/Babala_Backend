package com.babala.backend.security;
import com.babala.backend.exception.BusinessRuleException;
import org.springframework.stereotype.Component;
import java.nio.charset.StandardCharsets;
@Component
public class PasswordPolicy {
    public void validate(String password) {
        if(password==null||password.codePointCount(0,password.length())<8||password.getBytes(StandardCharsets.UTF_8).length>72||!password.codePoints().anyMatch(Character::isLetter)||!password.codePoints().anyMatch(Character::isDigit)) {
            throw new BusinessRuleException("Password must have at least 8 characters including a letter and a number, and at most 72 UTF-8 bytes");
        }
    }
}
