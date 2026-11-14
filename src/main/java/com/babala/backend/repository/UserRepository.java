package com.babala.backend.repository;
import com.babala.backend.entity.*;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.domain.*;
import org.springframework.data.repository.query.Param;
import java.util.*;
import java.math.BigDecimal;
import java.time.*;
public interface UserRepository extends JpaRepository<User,Long> {
    String SECURITY_SELECT="""
        select u.id as id,u.email as email,u.password as password,u.active as active,
            u.deletedAt as deletedAt,r.name as roleName,m.id as merchantId,c.id as customerId
        from User u
        left join UserRole ur on ur.user.id=u.id
        left join ur.role r
        left join Merchant m on m.user.id=u.id
        left join Customer c on c.user.id=u.id
        """;
    @Query(SECURITY_SELECT+" where u.id=:id")
    List<AccountSecurityView> securityById(@Param("id") Long id);
    @Query(SECURITY_SELECT+" where u.email=:email")
    List<AccountSecurityView> securityByEmail(@Param("email") String email);
    @Query(SECURITY_SELECT+" where u.phone=:phone")
    List<AccountSecurityView> securityByPhone(@Param("phone") String phone);
    Optional<User> findByEmail(String email);
    Optional<User> findByPhone(String phone);
    boolean existsByEmail(String email);
    boolean existsByPhone(String phone);
}
