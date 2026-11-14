package com.babala.backend.dto.order;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import com.babala.backend.entity.FulfillmentType;
import java.util.List;
public record CreateOrderRequest(
    @NotNull @Positive Long merchantId,
    @Positive Long customerId,
    @NotNull FulfillmentType fulfillmentType,
    @Positive Long shippingAddressId,
    @NotEmpty @Size(max=100) List<@NotNull @Valid CreateOrderItemRequest> items,
    @Size(max=1000) String customerNotes,
    @Size(max=500) String shippingAddress
) {
    public CreateOrderRequest(Long merchantId,Long customerId,FulfillmentType type,Long addressId,List<CreateOrderItemRequest> items,String notes) {
        this(merchantId,customerId,type,addressId,items,notes,null);
    }
    @AssertTrue(message="SHIPPING requires exactly one saved address or written address; PICKUP must omit both")
    public boolean isShippingAddressValid() {
        boolean written=shippingAddress!=null&&!shippingAddress.isBlank();
        if(fulfillmentType==null)return true;
        if(fulfillmentType==FulfillmentType.PICKUP)return shippingAddressId==null&&shippingAddress==null;
        return (shippingAddressId!=null)^written;
    }
}
