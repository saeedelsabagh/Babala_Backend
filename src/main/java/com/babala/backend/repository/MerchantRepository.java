package com.babala.backend.repository;
import com.babala.backend.entity.*;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.domain.*;
import org.springframework.data.repository.query.Param;
import java.util.*;
import java.math.BigDecimal;
import java.time.*;
public interface MerchantRepository extends JpaRepository<Merchant,Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE) @Query("select m from Merchant m where m.id=:id") Optional<Merchant> lockForReceiptPrint(@Param("id") Long id);
    @Query("select m from Merchant m where m.active=true and m.deletedAt is null and m.user.active=true and m.user.deletedAt is null and (m.businessName like concat(:q,'%') escape '!' or m.merchantCode like concat(:q,'%') escape '!')")
    Page<Merchant> publicSearch(@Param("q") String query,Pageable page);
    @EntityGraph(attributePaths="user") @Query("select m from Merchant m where (:delivery is null or m.offersDelivery=:delivery) and (m.businessName like concat(:q,'%') escape '!' or m.merchantCode like concat(:q,'%') escape '!' or m.user.email like concat(:q,'%') escape '!' or m.phone like concat(:q,'%') escape '!')")
    Page<Merchant> adminSearch(@Param("q") String query,@Param("delivery") Boolean delivery,Pageable page);
    long countByOffersDeliveryTrue();
    @Query("select m from Merchant m where m.offersDelivery=true and m.active=true and m.deletedAt is null and m.user.active=true and m.user.deletedAt is null and m.id<>:merchant and (m.businessName like concat(:q,'%') escape '!' or m.merchantCode like concat(:q,'%') escape '!')")
    Page<Merchant> deliveryOffices(@Param("merchant") Long merchantId,@Param("q") String query,Pageable page);
    Optional<Merchant> findByUserId(Long userId);
    boolean existsByMerchantCode(String code);
    Optional<Merchant> findByMerchantCodeAndActiveTrueAndDeletedAtIsNull(String code);
    Page<Merchant> findByActiveTrueAndDeletedAtIsNullAndBusinessNameStartingWith(String name,Pageable page);
}
