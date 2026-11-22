package com.babala.backend.repository;
import com.babala.backend.entity.*;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.domain.*;
import org.springframework.data.repository.query.Param;
import java.util.*;
import java.math.BigDecimal;
import java.time.*;
public interface ComplaintRepository extends JpaRepository<Complaint,Long> {
    @EntityGraph(attributePaths={"customer","merchant"}) @Query("select c from Complaint c where (:merchant is null or c.merchant.id=:merchant) and (:customer is null or c.customer.id=:customer)")
    Page<Complaint> adminSearch(@Param("merchant") Long merchant,@Param("customer") Long customer,Pageable page);
    Optional<Complaint> findByIdAndMerchantId(Long id,Long merchantId);
    @Lock(LockModeType.PESSIMISTIC_WRITE) @Query("select c from Complaint c where c.id=:id and c.merchant.id=:merchant") Optional<Complaint> lockForMerchant(@Param("id") Long id,@Param("merchant") Long merchantId);
    @EntityGraph(attributePaths={"customer","merchant"})
    Page<Complaint> findByMerchantId(Long merchantId,Pageable page);
    @EntityGraph(attributePaths={"customer","merchant"})
    Page<Complaint> findByCustomerId(Long customerId,Pageable page);
    @EntityGraph(attributePaths={"customer","merchant"})
    Page<Complaint> findByMerchantIdAndCustomerId(Long merchantId,Long customerId,Pageable page);
    long countByMerchantIdAndStatus(Long merchantId,ComplaintStatus status);
    long countByMerchantIdAndStatusIn(Long merchantId,Collection<ComplaintStatus> statuses);
    long countByMerchantIdAndCustomerIdAndStatusIn(Long merchantId,Long customerId,Collection<ComplaintStatus> statuses);
    long countByMerchantIdAndCustomerIdAndStatus(Long merchantId,Long customerId,ComplaintStatus status);
}
