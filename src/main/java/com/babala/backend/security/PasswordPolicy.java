package com.babala.backend.security;
import com.babala.backend.exception.BusinessRuleException;
import org.springframework.stereotype.Component;
import java.nio.charset.StandardCharsets;
@Component
public class PasswordPolicy {
    public void validate(String password) {
        if(password==null||password.length()<8||password.getBytes(StandardCharsets.UTF_8).length>72) {
            throw new BusinessRuleException("Password must have at least 8 characters and at most 72 UTF-8 bytes");
        }
    }
}
