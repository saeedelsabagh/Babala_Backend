package com.babala.backend.security;
import com.babala.backend.repository.RoleRepository;
import com.babala.backend.entity.Role;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
@Component @RequiredArgsConstructor
public class AdminBootstrap implements ApplicationRunner {
    private final RoleRepository roles;
    // Seed allowed roles only. No default administrator or shared password is created.
    @Override public void run(ApplicationArguments args) {
        for(String name:java.util.List.of("CUSTOMER","MERCHANT")) {
            if(roles.findByName(name).isEmpty()) { var role=new Role();role.setName(name);roles.save(role); }
        }
    }
}
