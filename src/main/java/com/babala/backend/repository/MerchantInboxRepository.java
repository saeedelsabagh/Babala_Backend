package com.babala.backend.repository;
import com.babala.backend.entity.Order;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.domain.*;
import org.springframework.data.repository.query.Param;

public interface MerchantInboxRepository extends JpaRepository<Order,Long> {
    interface Entry { Long getEntryId(); String getKind(); }
    String ROWS="""
        select o.id entryId, 'ORDER' kind, o.created_at createdAt from orders o
        join customers c on c.id=o.customer_id
        where o.merchant_id=:merchant and (o.status in ('NEW','CONFIRMED','PREPARING') or ((:office=true or o.fulfillment_type='DINE_IN') and o.status='READY_FOR_PICKUP'))
        and (c.full_name like concat(:q,'%') escape '!' or o.order_number like concat(:q,'%') escape '!')
        union all
        select r.id entryId, 'DELIVERY' kind, r.created_at createdAt from delivery_requests r
        join orders o on o.id=r.order_id join customers c on c.id=o.customer_id
        join merchants m on m.id=o.merchant_id
        where r.delivery_merchant_id=:merchant and r.status in ('PENDING','ACCEPTED')
        and o.status not in ('CANCELLED','DELIVERED','COMPLETED')
        and (c.full_name like concat(:q,'%') escape '!' or o.order_number like concat(:q,'%') escape '!'
        or m.business_name like concat(:q,'%') escape '!')
        """;
    @Query(value="select entryId,kind from ("+ROWS+") inbox order by createdAt desc,entryId desc,kind",countQuery="select count(*) from ("+ROWS+") inbox",nativeQuery=true)
    Page<Entry> inbox(@Param("merchant") Long merchant,@Param("office") boolean office,@Param("q") String query,Pageable page);
    String UNPRINTED="select entryId,kind,createdAt from ("+ROWS+") inbox where not exists (select 1 from receipt_prints p where p.merchant_id=:merchant and p.kind=inbox.kind and p.source_id=inbox.entryId)";
    @Query(value="select entryId,kind from ("+UNPRINTED+") pending order by createdAt desc,entryId desc,kind",countQuery="select count(*) from ("+UNPRINTED+") pending",nativeQuery=true)
    Page<Entry> unprinted(@Param("merchant") Long merchant,@Param("office") boolean office,@Param("q") String query,Pageable page);
}
