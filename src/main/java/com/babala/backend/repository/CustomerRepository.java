package com.babala.backend.repository;
import com.babala.backend.entity.*;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.domain.*;
import org.springframework.data.repository.query.Param;
import java.util.*;
import java.math.BigDecimal;
import java.time.*;
public interface CustomerRepository extends JpaRepository<Customer,Long> {
    @EntityGraph(attributePaths="user") @Query("select c from Customer c left join c.user u where c.fullName like concat(:q,'%') escape '!' or u.email like concat(:q,'%') escape '!' or coalesce(u.phone,c.guestPhone) like concat(:q,'%') escape '!'")
    Page<Customer> adminSearch(@Param("q") String query,Pageable page);
    Optional<Customer> findByUserId(Long userId);
    @Lock(LockModeType.PESSIMISTIC_WRITE) @Query("select c from Customer c left join c.user u where c.id=:id") Optional<Customer> lockById(@Param("id") Long id);
}
