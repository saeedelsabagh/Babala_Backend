package com.babala.backend.repository;
import java.time.LocalDateTime;
// A database projection: load the account, role and profile IDs in one round trip.
public interface AccountSecurityView {
    Long getId();
    String getEmail();
    String getPassword();
    Boolean getActive();
    LocalDateTime getDeletedAt();
    String getRoleName();
    Long getMerchantId();
    Long getCustomerId();
}
