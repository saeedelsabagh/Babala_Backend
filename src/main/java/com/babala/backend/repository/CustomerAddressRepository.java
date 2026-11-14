package com.babala.backend.repository;
import com.babala.backend.entity.*;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.domain.*;
import org.springframework.data.repository.query.Param;
import java.util.*;
import java.math.BigDecimal;
import java.time.*;
public interface CustomerAddressRepository extends JpaRepository<CustomerAddress,Long> {
    Optional<CustomerAddress> findByIdAndCustomerId(Long id,Long customerId);
    Page<CustomerAddress> findByCustomerId(Long customerId,Pageable page);
    List<CustomerAddress> findByCustomerIdAndDefaultAddressTrue(Long customerId);
}
