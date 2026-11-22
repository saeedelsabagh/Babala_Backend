package com.babala.backend.repository;
import com.babala.backend.entity.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.domain.*;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import java.util.*;
public interface DeliveryRequestRepository extends JpaRepository<DeliveryRequest,Long> {
    boolean existsByDeliveryMerchantIdAndOrderMerchantId(Long office,Long sender);
    @Query("select count(distinct r.order.merchant.id) from DeliveryRequest r where r.deliveryMerchant.id=:office")
    long countBusinessCustomers(@Param("office") Long office);
    long countByDeliveryMerchantIdAndOrderMerchantId(Long office,Long sender);
    long countByDeliveryMerchantIdAndOrderMerchantIdAndStatus(Long office,Long sender,DeliveryRequestStatus status);
    @EntityGraph(attributePaths={"order","order.customer","order.customer.user","order.merchant","deliveryMerchant"})
    Page<DeliveryRequest> findByDeliveryMerchantIdAndOrderMerchantIdAndStatusNot(Long office,Long sender,DeliveryRequestStatus status,Pageable page);
    @Query("select count(distinct r.order.id) from DeliveryRequest r where r.deliveryMerchant.id=:merchant and r.status in ('PENDING','ACCEPTED','COMPLETED')")
    long countIncomingOrders(@Param("merchant") Long merchant);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from DeliveryRequest r where r.order.id=:orderId and r.status in :statuses")
    List<DeliveryRequest> lockActive(@Param("orderId") Long orderId,@Param("statuses") Collection<DeliveryRequestStatus> statuses);
    @EntityGraph(attributePaths={"order","order.customer","order.customer.user","order.merchant","deliveryMerchant"})
    Page<DeliveryRequest> findByDeliveryMerchantIdAndStatusNot(Long merchantId,DeliveryRequestStatus status,Pageable page);
    @EntityGraph(attributePaths={"order","order.customer","order.customer.user","order.merchant","deliveryMerchant"})
    Page<DeliveryRequest> findByOrderIdAndStatusNot(Long orderId,DeliveryRequestStatus status,Pageable page);
    @Query("select count(r) from DeliveryRequest r where r.deliveryMerchant.id=:merchantId and r.status=:status and r.order.status not in ('CANCELLED','DELIVERED','COMPLETED')")
    long countByDeliveryMerchantIdAndStatus(@Param("merchantId") Long merchantId,@Param("status") DeliveryRequestStatus status);
    boolean existsByOrderIdAndStatusIn(Long orderId,Collection<DeliveryRequestStatus> statuses);
    List<DeliveryRequest> findByOrderIdAndStatusIn(Long orderId,Collection<DeliveryRequestStatus> statuses);
    @Lock(LockModeType.PESSIMISTIC_WRITE) @Query("select r from DeliveryRequest r where r.id=:id")
    Optional<DeliveryRequest> lockRequest(@Param("id") Long id);
}
