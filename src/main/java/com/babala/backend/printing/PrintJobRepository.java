package com.babala.backend.printing;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.data.domain.Pageable;
import jakarta.persistence.LockModeType;
import java.util.*;
public interface PrintJobRepository extends JpaRepository<PrintJob,String> {
 Optional<PrintJob> findByMerchantIdAndSourceTypeAndSourceId(Long merchant,String type,Long source);
 boolean existsByMerchantIdAndSourceTypeAndSourceId(Long merchant,String type,Long source);
 @Query("select j from PrintJob j where j.merchant.id=:merchant and j.status in :states order by j.createdAt,j.id") List<PrintJob> pending(@Param("merchant") Long merchant,@Param("states") Collection<String> states,Pageable page);
 Optional<PrintJob> findByIdAndMerchantId(String id,Long merchant);
 @Lock(LockModeType.PESSIMISTIC_WRITE) @Query("select j from PrintJob j where j.id=:id and j.merchant.id=:merchant") Optional<PrintJob> locked(@Param("id") String id,@Param("merchant") Long merchant);
 @Query("select j from PrintJob j where j.order.id=:order and j.status in ('PENDING','FAILED','CLAIMED','PRINTING')") List<PrintJob> forCancellation(@Param("order") Long order);
}
