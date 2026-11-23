package com.babala.backend.security;
import com.babala.backend.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;
@Service @RequiredArgsConstructor
public class CustomUserDetailsService implements UserDetailsService {
    private final UserRepository users;
    @Override @Transactional(readOnly=true)
    public UserPrincipal loadUserByUsername(String identifier) {
        return principal(identifier.contains("@")
            ?users.securityByEmail(identifier.trim().toLowerCase(Locale.ROOT))
            :users.securityByPhone(identifier.trim()));
    }
    @Transactional(readOnly=true)
    public UserPrincipal loadById(Long id) { return principal(users.securityById(id)); }
    private UserPrincipal principal(List<AccountSecurityView> rows) {
        if(rows.isEmpty()||rows.stream().map(AccountSecurityView::getId).distinct().count()!=1)throw new UsernameNotFoundException("Invalid login credentials");
        var account=rows.get(0);
        var roles=rows.stream().map(AccountSecurityView::getRoleName).filter(Objects::nonNull).distinct().toList();
        return new UserPrincipal(account.getId(),account.getEmail(),account.getPassword(),roles,
            account.getMerchantId(),account.getCustomerId(),Boolean.TRUE.equals(account.getActive())&&account.getDeletedAt()==null);
    }
}
