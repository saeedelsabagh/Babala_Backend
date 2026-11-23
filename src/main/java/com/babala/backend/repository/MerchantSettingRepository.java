package com.babala.backend.repository;
import com.babala.backend.entity.*;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.domain.*;
import org.springframework.data.repository.query.Param;
import java.util.*;
import java.math.BigDecimal;
import java.time.*;
public interface MerchantSettingRepository extends JpaRepository<MerchantSetting,Long> {
    @Lock(LockModeType.PESSIMISTIC_READ) @Query("select s from MerchantSetting s where s.merchant.id=:merchant") Optional<MerchantSetting> lockForPrinting(@Param("merchant") Long merchant);
    Optional<MerchantSetting> findByMerchantId(Long merchantId);
}
