package com.babala.backend.security;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import java.util.*;
public record UserPrincipal(Long id,String email,String password,List<String> roles,Long merchantId,Long customerId,boolean active) implements UserDetails {
    @Override public String getUsername() { return email; }
    @Override public String getPassword() { return password; }
    @Override public Collection<? extends GrantedAuthority> getAuthorities() {
        return roles.stream().map(role -> new SimpleGrantedAuthority("ROLE_"+role)).toList();
    }
    @Override public boolean isEnabled() { return active; }
    public boolean isMerchant() { return roles.contains("MERCHANT"); }
    public boolean isAdmin() { return roles.contains("ADMIN")||roles.contains("SUPER_ADMIN"); }
}
