package com.babala.backend.repository;
import com.babala.backend.entity.*;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.domain.*;
import org.springframework.data.repository.query.Param;
import java.util.*;
import java.math.BigDecimal;
import java.time.*;
public interface AuthSessionRepository extends JpaRepository<AuthSession,String> {
    @Modifying @Query("delete from AuthSession s where s.user.id=:userId")
    int revokeForUser(@Param("userId") Long userId);
    boolean existsByIdAndUserIdAndExpiresAtAfter(String id,Long userId,Instant now);
    @Modifying @Query("delete from AuthSession s where s.expiresAt < :now") int deleteExpired(@Param("now") Instant now);
}
