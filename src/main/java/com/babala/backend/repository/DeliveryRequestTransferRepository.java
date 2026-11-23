package com.babala.backend.repository;
import com.babala.backend.entity.DeliveryRequestTransfer;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
public interface DeliveryRequestTransferRepository extends JpaRepository<DeliveryRequestTransfer,Long> {
    @Query("select count(t)>0 from DeliveryRequestTransfer t where t.deliveryRequest.id=:request and (t.fromMerchant.id=:merchant or t.toMerchant.id=:merchant)")
    boolean participated(@Param("request") Long request,@Param("merchant") Long merchant);
}
