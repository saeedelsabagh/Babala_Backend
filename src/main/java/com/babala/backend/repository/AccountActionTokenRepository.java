package com.babala.backend.repository;
import com.babala.backend.entity.AccountActionToken;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.util.Optional;
public interface AccountActionTokenRepository extends JpaRepository<AccountActionToken,Long> {
 @Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE) @Query("select t from AccountActionToken t where t.user.id=:user and t.purpose='RESET_PASSWORD'")
 Optional<AccountActionToken> lockResetForUser(@Param("user") Long user);
 @Modifying @Query("delete from AccountActionToken t where t.user.id=:user and t.purpose=:purpose")
 int deletePurpose(@Param("user") Long user,@Param("purpose") String purpose);
 @Modifying @Query("delete from AccountActionToken t where t.user.id=:user")
 int deleteForUser(@Param("user") Long user);
}
