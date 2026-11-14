package com.babala.backend.repository;
import com.babala.backend.entity.*;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.domain.*;
import org.springframework.data.repository.query.Param;
import java.util.*;
import java.math.BigDecimal;
import java.time.*;
public interface ProductRepository extends JpaRepository<Product,Long> {
    Optional<Product> findByIdAndMerchantId(Long id,Long merchantId);
    @Query("select p from Product p where p.merchant.id=:merchant and (p.name like concat(:q,'%') escape '!' or p.sku like concat(:q,'%') escape '!')")
    Page<Product> search(@Param("merchant") Long merchant,@Param("q") String query,Pageable page);
    long countByMerchantId(Long merchantId);
}
