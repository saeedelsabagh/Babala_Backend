package com.babala.backend.repository;
import com.babala.backend.entity.Order;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.domain.*;
import org.springframework.data.repository.query.Param;
import java.math.BigDecimal;
import java.util.*;
public interface AdminAnalyticsRepository extends JpaRepository<Order,Long> {
 interface Aggregate {Long getOwnerId();Long getOrderCount();Long getCancelledOrderCount();BigDecimal getTotalAmount();BigDecimal getMinAmount();BigDecimal getMaxAmount();Long getPartnerCount();}
 interface Partner extends Aggregate {String getName();String getCode();}
 interface StatusCount {String getStatus();Long getTotal();}
 String TOTALS="count(o) as orderCount, sum(case when o.status='CANCELLED' then 1 else 0 end) as cancelledOrderCount, coalesce(sum(case when o.status<>'CANCELLED' then o.totalAmount else 0 end),0) as totalAmount, min(case when o.status<>'CANCELLED' then o.totalAmount else null end) as minAmount, max(case when o.status<>'CANCELLED' then o.totalAmount else null end) as maxAmount";
 @Query("select o.customer.id as ownerId,"+TOTALS+",count(distinct o.merchant.id) as partnerCount from Order o where o.customer.id in :ids group by o.customer.id")
 List<Aggregate> customerTotals(@Param("ids") Collection<Long> ids);
 @Query("select o.merchant.id as ownerId,"+TOTALS+",count(distinct o.customer.id) as partnerCount from Order o where o.merchant.id in :ids group by o.merchant.id")
 List<Aggregate> merchantTotals(@Param("ids") Collection<Long> ids);
 @Query(value="select o.merchant.id as ownerId,o.merchant.businessName as name,o.merchant.merchantCode as code,"+TOTALS+",1L as partnerCount from Order o where o.customer.id=:id group by o.merchant.id,o.merchant.businessName,o.merchant.merchantCode order by count(o) desc,o.merchant.id",countQuery="select count(distinct o.merchant.id) from Order o where o.customer.id=:id")
 Page<Partner> customerMerchants(@Param("id") Long id,Pageable page);
 @Query(value="select o.customer.id as ownerId,o.customer.fullName as name,'' as code,"+TOTALS+",1L as partnerCount from Order o where o.merchant.id=:id group by o.customer.id,o.customer.fullName order by count(o) desc,o.customer.id",countQuery="select count(distinct o.customer.id) from Order o where o.merchant.id=:id")
 Page<Partner> merchantCustomers(@Param("id") Long id,Pageable page);
 @EntityGraph(attributePaths={"merchant","customer","customer.user"})
 @Query("select o from Order o where (:merchant is null or o.merchant.id=:merchant) and (:customer is null or o.customer.id=:customer) and (:status is null or o.status=:status) and (o.orderNumber like concat(:q,'%') escape '!' or o.customer.fullName like concat(:q,'%') escape '!' or o.merchant.businessName like concat(:q,'%') escape '!')")
 Page<Order> searchOrders(@Param("merchant") Long merchant,@Param("customer") Long customer,@Param("status") com.babala.backend.entity.OrderStatus status,@Param("q") String query,Pageable page);
 @Query("select coalesce(sum(o.totalAmount),0) from Order o where o.status<>'CANCELLED'") BigDecimal platformSales();
 @Query("select cast(o.status as string) as status,count(o) as total from Order o group by o.status") List<StatusCount> orderStatuses();
 @Query("select cast(c.status as string) as status,count(c) as total from Complaint c group by c.status") List<StatusCount> complaintStatuses();
 String DELIVERY_FROM=" from DeliveryRequest r join r.order o where r.status in ('PENDING','ACCEPTED','COMPLETED') ";
 @Query(value="select o.merchant.id as ownerId,o.merchant.businessName as name,o.merchant.merchantCode as code,"+TOTALS+",1L as partnerCount"+DELIVERY_FROM+"and r.deliveryMerchant.id=:id group by o.merchant.id,o.merchant.businessName,o.merchant.merchantCode order by count(o) desc,o.merchant.id",countQuery="select count(distinct o.merchant.id)"+DELIVERY_FROM+"and r.deliveryMerchant.id=:id")
 Page<Partner> incomingPartners(@Param("id") Long id,Pageable page);
 @Query(value="select r.deliveryMerchant.id as ownerId,r.deliveryMerchant.businessName as name,r.deliveryMerchant.merchantCode as code,"+TOTALS+",1L as partnerCount"+DELIVERY_FROM+"and o.merchant.id=:id group by r.deliveryMerchant.id,r.deliveryMerchant.businessName,r.deliveryMerchant.merchantCode order by count(o) desc,r.deliveryMerchant.id",countQuery="select count(distinct r.deliveryMerchant.id)"+DELIVERY_FROM+"and o.merchant.id=:id")
 Page<Partner> outgoingPartners(@Param("id") Long id,Pageable page);
 @Query(value="select r.deliveryMerchant.id as ownerId,r.deliveryMerchant.businessName as name,r.deliveryMerchant.merchantCode as code,"+TOTALS+",1L as partnerCount"+DELIVERY_FROM+"and o.customer.id=:id group by r.deliveryMerchant.id,r.deliveryMerchant.businessName,r.deliveryMerchant.merchantCode order by count(o) desc,r.deliveryMerchant.id",countQuery="select count(distinct r.deliveryMerchant.id)"+DELIVERY_FROM+"and o.customer.id=:id")
 Page<Partner> customerDeliveryPartners(@Param("id") Long id,Pageable page);
}
