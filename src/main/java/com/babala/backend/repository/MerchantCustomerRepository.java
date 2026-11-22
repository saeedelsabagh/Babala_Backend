package com.babala.backend.repository;
import com.babala.backend.entity.*;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.domain.*;
import org.springframework.data.repository.query.Param;
import java.util.*;
import java.math.BigDecimal;
import java.time.*;
public interface MerchantCustomerRepository extends JpaRepository<MerchantCustomer,Long> {
    Optional<MerchantCustomer> findByMerchantIdAndCustomerId(Long merchantId,Long customerId);
    boolean existsByMerchantIdAndCustomerId(Long merchantId,Long customerId);
    long countByMerchantId(Long merchantId);
    @Query("select mc from MerchantCustomer mc join fetch mc.customer c left join fetch c.user u where mc.merchant.id=:merchant and (c.fullName like concat(:q,'%') escape '!' or coalesce(u.phone,c.guestPhone) like concat(:q,'%') escape '!')")
    Page<MerchantCustomer> search(@Param("merchant") Long merchantId,@Param("q") String query,Pageable page);
}
