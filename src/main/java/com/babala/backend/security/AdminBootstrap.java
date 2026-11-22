package com.babala.backend.security;
import com.babala.backend.repository.RoleRepository;
import com.babala.backend.entity.Role;
import com.babala.backend.entity.User;
import com.babala.backend.entity.UserRole;
import com.babala.backend.repository.UserRepository;
import com.babala.backend.repository.UserRoleRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.crypto.password.PasswordEncoder;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
@Component @RequiredArgsConstructor
public class AdminBootstrap implements ApplicationRunner {
    private final RoleRepository roles;
    private final UserRepository users;
    private final UserRoleRepository links;
    private final PasswordEncoder encoder;
    private final PasswordPolicy passwords;
    @Value("${BABALA_INITIAL_ADMIN_EMAIL:}") private String email;
    @Value("${BABALA_INITIAL_ADMIN_PASSWORD:}") private String password;
    @Value("${BABALA_INITIAL_ADMIN_NAME:مدير المنصة}") private String name;
    // Optional one-time setup, with no shared/default administrator credentials.
    @Override @Transactional public void run(ApplicationArguments args) {
        for(String name:java.util.List.of("CUSTOMER","MERCHANT","ADMIN","SUPER_ADMIN")) {
            if(roles.findByName(name).isEmpty()) { var role=new Role();role.setName(name);roles.save(role); }
        }
        if(email.isBlank()&&password.isBlank()||users.countAdministrators()>0)return;
        String normalized=email.trim().toLowerCase(java.util.Locale.ROOT);
        if(!normalized.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+")||normalized.length()>150||name.isBlank()||name.length()>150)throw new IllegalStateException("Initial administrator details are invalid");
        passwords.validate(password);
        if(users.existsByEmail(normalized))throw new IllegalStateException("Initial administrator email belongs to an existing account; no role was changed");
        var user=new User();user.setEmail(normalized);user.setDisplayName(name.trim());user.setPassword(encoder.encode(password));users.save(user);
        var link=new UserRole();link.setUser(user);link.setRole(roles.findByName("SUPER_ADMIN").orElseThrow());links.save(link);
    }
}
