package com.babala.backend.repository;
import com.babala.backend.entity.*;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.domain.*;
import org.springframework.data.repository.query.Param;
import java.util.*;
import java.math.BigDecimal;
import java.time.*;
public interface ShipmentRepository extends JpaRepository<Shipment,Long> {
    Optional<Shipment> findByOrderId(Long orderId);
    Optional<Shipment> findByIdAndOrderMerchantId(Long id,Long merchantId);
    @EntityGraph(attributePaths={"order","order.customer"})
    Page<Shipment> findByOrderMerchantId(Long merchantId,Pageable page);
}
