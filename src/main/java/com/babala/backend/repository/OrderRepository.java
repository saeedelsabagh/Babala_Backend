package com.babala.backend.repository;
import com.babala.backend.entity.*;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.domain.*;
import org.springframework.data.repository.query.Param;
import java.util.*;
import java.math.BigDecimal;
import java.time.*;
public interface OrderRepository extends JpaRepository<Order,Long> {
    Optional<Order> findByGuestRequestId(String requestId);
    @Lock(LockModeType.PESSIMISTIC_WRITE) @Query("select o from Order o where o.id=:id")
    Optional<Order> lockForDelivery(@Param("id") Long id);
    Optional<Order> findByIdAndMerchantId(Long id,Long merchantId);
    Optional<Order> findByIdAndCustomerId(Long id,Long customerId);
    @Lock(LockModeType.PESSIMISTIC_WRITE) @Query("select o from Order o where o.id=:id and o.merchant.id=:merchant")
    Optional<Order> lockForMerchant(@Param("id") Long id,@Param("merchant") Long merchantId);
    @Lock(LockModeType.PESSIMISTIC_WRITE) @Query("select o from Order o where o.id=:id and o.customer.id=:customer")
    Optional<Order> lockForCustomer(@Param("id") Long id,@Param("customer") Long customerId);
    @Query("select o from Order o where o.merchant.id=:merchant and (:status is null or o.status=:status) and o.status in :visibleStatuses and (:type is null or o.fulfillmentType=:type) and (o.orderNumber like concat(:q,'%') escape '!' or o.customer.fullName like concat(:q,'%') escape '!')")
    @EntityGraph(attributePaths={"customer","customer.user","merchant"})
    Page<Order> merchantOrders(@Param("merchant") Long merchantId,@Param("q") String query,@Param("status") OrderStatus status,@Param("visibleStatuses") Collection<OrderStatus> visibleStatuses,@Param("type") FulfillmentType type,Pageable page);
    @EntityGraph(attributePaths={"customer","customer.user","merchant"})
    Page<Order> findByCustomerId(Long customerId,Pageable page);
    @EntityGraph(attributePaths={"customer","customer.user","merchant"})
    Page<Order> findByCustomerIdAndStatusNot(Long customerId,OrderStatus status,Pageable page);
    @EntityGraph(attributePaths={"customer","customer.user","merchant"})
    Page<Order> findByMerchantIdAndCustomerId(Long merchantId,Long customerId,Pageable page);
    @EntityGraph(attributePaths={"customer","customer.user","merchant"})
    Page<Order> findByMerchantIdAndCustomerIdAndStatusNot(Long merchantId,Long customerId,OrderStatus status,Pageable page);
    long countByMerchantId(Long merchantId);
    long countByMerchantIdAndStatus(Long merchantId,OrderStatus status);
    long countByMerchantIdAndCustomerId(Long merchantId,Long customerId);
    @Query("select coalesce(sum(o.totalAmount),0) from Order o where o.merchant.id=:merchant and o.status<>com.babala.backend.entity.OrderStatus.CANCELLED")
    BigDecimal sales(@Param("merchant") Long merchantId);
    @Query("select coalesce(sum(o.totalAmount),0) from Order o where o.merchant.id=:merchant and o.customer.id=:customer and o.status<>com.babala.backend.entity.OrderStatus.CANCELLED")
    BigDecimal customerSales(@Param("merchant") Long merchantId,@Param("customer") Long customerId);
    @Query("select year(o.createdAt) as year, month(o.createdAt) as month, day(o.createdAt) as day, hour(o.createdAt) as hour, count(o) as total from Order o where o.merchant.id=:merchant and o.createdAt>=:start and o.createdAt<:end group by year(o.createdAt),month(o.createdAt),day(o.createdAt),hour(o.createdAt)")
    List<HourlyOrderCount> hourlyCounts(@Param("merchant") Long merchantId,@Param("start") LocalDateTime start,@Param("end") LocalDateTime end);
}
