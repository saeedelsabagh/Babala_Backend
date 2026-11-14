package com.babala.backend.repository;
import com.babala.backend.entity.*;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.domain.*;
import org.springframework.data.repository.query.Param;
import java.util.*;
import java.math.BigDecimal;
import java.time.*;
public interface CategoryRepository extends JpaRepository<Category,Long> {
    Optional<Category> findByIdAndMerchantId(Long id,Long merchantId);
    Page<Category> findByMerchantIdAndNameStartingWith(Long merchantId,String name,Pageable page);
    Page<Category> findByMerchantIdAndActiveTrueAndNameStartingWith(Long merchantId,String name,Pageable page);
}
