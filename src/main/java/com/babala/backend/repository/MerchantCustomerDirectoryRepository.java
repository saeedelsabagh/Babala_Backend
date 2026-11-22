package com.babala.backend.repository;
import com.babala.backend.entity.MerchantCustomer;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.domain.*;
import org.springframework.data.repository.query.Param;
public interface MerchantCustomerDirectoryRepository extends JpaRepository<MerchantCustomer,Long> {
 interface Entry {Long getEntryId();String getKind();}
 String ROWS="""
   select c.id entryId,'CUSTOMER' kind,mc.last_order_at activityAt from merchant_customers mc
   join customers c on c.id=mc.customer_id left join users u on u.id=c.user_id
   where mc.merchant_id=:merchant and (c.full_name like concat(:q,'%') escape '!' or coalesce(u.phone,c.guest_phone) like concat(:q,'%') escape '!' or u.email like concat(:q,'%') escape '!')
   union all
   select m.id entryId,'MERCHANT' kind,max(r.created_at) activityAt from delivery_requests r
   join orders o on o.id=r.order_id join merchants m on m.id=o.merchant_id join users u on u.id=m.user_id
   where r.delivery_merchant_id=:merchant and (m.business_name like concat(:q,'%') escape '!' or m.phone like concat(:q,'%') escape '!' or u.email like concat(:q,'%') escape '!' or m.merchant_code like concat(:q,'%') escape '!')
   group by m.id
   """;
 @Query(value="select entryId,kind from ("+ROWS+") directory order by activityAt desc,kind,entryId desc",countQuery="select count(*) from ("+ROWS+") directory",nativeQuery=true)
 Page<Entry> directory(@Param("merchant") Long merchant,@Param("q") String query,Pageable page);
}
