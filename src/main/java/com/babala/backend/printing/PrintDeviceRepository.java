package com.babala.backend.printing;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import java.util.Optional;
public interface PrintDeviceRepository extends JpaRepository<PrintDevice,String> {
 @EntityGraph(attributePaths={"merchant","merchant.user"}) Optional<PrintDevice> findByAccessHash(String hash);
 @EntityGraph(attributePaths={"merchant","merchant.user"}) @Query("select d from PrintDevice d where d.refreshHash=:hash or d.previousRefreshHash=:hash") Optional<PrintDevice> refresh(@Param("hash") String hash);
 @Lock(LockModeType.PESSIMISTIC_WRITE) @Query("select d from PrintDevice d where d.id=:id") Optional<PrintDevice> locked(@Param("id") String id);
 @Lock(LockModeType.PESSIMISTIC_WRITE) @Query("select d from PrintDevice d where d.merchant.id=:merchant") Optional<PrintDevice> forMerchant(@Param("merchant") Long merchant);
}
