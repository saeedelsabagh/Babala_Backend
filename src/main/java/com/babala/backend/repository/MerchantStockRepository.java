package com.babala.backend.repository;
import com.babala.backend.entity.*;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.domain.*;
import org.springframework.data.repository.query.Param;
import java.util.*;
import java.math.BigDecimal;
import java.time.*;
public interface MerchantStockRepository extends JpaRepository<MerchantStock,Long> {
    @EntityGraph(attributePaths={"product","product.category"})
    @Query("select s from MerchantStock s where s.merchant.id=:merchant and s.product.lowStockThreshold is not null and s.quantity<s.product.lowStockThreshold")
    Page<MerchantStock> lowStock(@Param("merchant") Long merchantId,Pageable page);
    Optional<MerchantStock> findByProductIdAndMerchantId(Long productId,Long merchantId);
    List<MerchantStock> findByMerchantIdAndProductIdIn(Long merchantId,List<Long> productIds);
    @Lock(LockModeType.PESSIMISTIC_WRITE) @Query("select s from MerchantStock s where s.product.id=:product and s.merchant.id=:merchant")
    Optional<MerchantStock> lockStock(@Param("product") Long productId,@Param("merchant") Long merchantId);
}
