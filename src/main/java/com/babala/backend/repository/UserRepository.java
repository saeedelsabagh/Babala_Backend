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
    @Query("select u from User u where (:type='' or exists(select r.id from UserRole r where r.user.id=u.id and r.role.name=:type) or (:type='DELIVERY' and exists(select m.id from Merchant m where m.user.id=u.id and m.offersDelivery=true))) and (u.email like concat(:q,'%') escape '!' or u.phone like concat(:q,'%') escape '!' or u.displayName like concat(:q,'%') escape '!' or exists(select c.id from Customer c where c.user.id=u.id and c.fullName like concat(:q,'%') escape '!') or exists(select m.id from Merchant m where m.user.id=u.id and (m.businessName like concat(:q,'%') escape '!' or m.merchantCode like concat(:q,'%') escape '!')))")
    Page<User> adminSearch(@Param("q") String query,@Param("type") String type,Pageable page);
    @Lock(LockModeType.PESSIMISTIC_WRITE) @Query("select u from User u where u.id=:id")
    Optional<User> lockById(@Param("id") Long id);
    @Query("select count(ur) from UserRole ur where ur.role.name in ('ADMIN','SUPER_ADMIN')")
    long countAdministrators();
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
