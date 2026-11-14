package com.babala.backend.repository;
import com.babala.backend.entity.*;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.domain.*;
import org.springframework.data.repository.query.Param;
import java.util.*;
import java.math.BigDecimal;
import java.time.*;
public interface OrderShippingDetailRepository extends JpaRepository<OrderShippingDetail,Long> {
    Optional<OrderShippingDetail> findByOrderId(Long orderId);
}
