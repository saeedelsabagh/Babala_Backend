package com.babala.backend.service;
import com.babala.backend.entity.*;
import com.babala.backend.repository.*;
import com.babala.backend.dto.api.*;
import com.babala.backend.exception.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.access.AccessDeniedException;
import java.math.*;
import java.time.*;
import java.util.*;

@Service @RequiredArgsConstructor @Transactional
public class OrderService {
    private final DeliveryRequestRepository deliveryRequests;
    private final OrderRepository orders;
    private final OrderItemRepository items;
    private final OrderShippingDetailRepository shippingDetails;
    private final OrderStatusHistoryRepository history;
    private final CustomerAddressRepository addresses;
    private final CustomerRepository customers;
    private final MerchantCustomerRepository merchantCustomers;
    private final MerchantStockRepository stocks;
    private final InventoryMovementRepository movements;
    private final ShipmentRepository shipments;
    private final CurrentUserService current;
    private final MerchantService merchants;
    private final MerchantSettingService settings;
    private final ProductService products;
    private final NotificationService notifications;
    private final com.babala.backend.printing.PrintJobs printing;
    public OrderResponse create(com.babala.backend.dto.order.CreateOrderRequest request) {
        Customer customer=current.customer();
        if(request.customerId()!=null&&!request.customerId().equals(customer.getId()))throw new AccessDeniedException("You can only order for yourself");
        // Serialize this customer's first relationship/address creation across simultaneous requests.
        customer=customers.lockById(customer.getId()).orElseThrow();
        return detail(createFor(request,customer,current.user()));
    }
    public Order createFor(com.babala.backend.dto.order.CreateOrderRequest request,Customer customer,User actor) {
        Merchant merchant=merchants.active(request.merchantId());
        SettingsResponse policy=settings.get(merchant.getId());
        if(!policy.acceptsOrders())throw new BusinessRuleException("Merchant is not accepting orders");
        if(request.fulfillmentType()==FulfillmentType.SHIPPING&&!policy.allowsShipping())throw new BusinessRuleException("Shipping is not available");
        if(request.fulfillmentType()!=FulfillmentType.SHIPPING&&!policy.allowsPickup())throw new BusinessRuleException("Pickup is not available");
        var existing=merchantCustomers.findByMerchantIdAndCustomerId(merchant.getId(),customer.getId());
        if(existing.isPresent()&&Boolean.TRUE.equals(existing.get().getBlocked()))throw new AccessDeniedException("Ordering is disabled for this customer at this merchant");
        Order order=new Order();order.setMerchant(merchant);order.setCustomer(customer);order.setOrderNumber("ORD-"+UUID.randomUUID().toString().replace("-", "").substring(0,24).toUpperCase(Locale.ROOT));
        order.setShippingFee(request.fulfillmentType()==FulfillmentType.SHIPPING?policy.shippingFee():BigDecimal.ZERO);
        order.setStatus(OrderStatus.NEW);order.setFulfillmentType(request.fulfillmentType());order.setCustomerNotes(request.customerNotes());order.setTableNumber(request.tableNumber()==null||request.tableNumber().isBlank()?null:request.tableNumber().trim());
        if(request.fulfillmentType()==FulfillmentType.SHIPPING)order.setShippingAddress(resolveAddress(customer,request));
        order.setSubtotal(BigDecimal.ZERO);order.setDiscount(BigDecimal.ZERO);order.setTotalAmount(order.getShippingFee());orders.save(order);
        if(order.getShippingAddress()!=null)saveShippingSnapshot(order);
        // Merge duplicate product lines and lock stock in product-ID order to avoid deadlocks.
        var quantities=new TreeMap<Long,BigDecimal>();
        for(var item:request.items())quantities.merge(item.productId(),item.quantity(),BigDecimal::add);
        BigDecimal subtotal=BigDecimal.ZERO;
        for(var entry:quantities.entrySet()) {
            Product product=products.owned(entry.getKey(),merchant.getId());
            if(!Boolean.TRUE.equals(product.getAvailable()))throw new BusinessRuleException("Product is unavailable: "+product.getName());
            if(entry.getValue().scale()>3||entry.getValue().compareTo(new BigDecimal("999999999.999"))>0)throw new BusinessRuleException("Quantity is too large");
            MerchantStock stock=stocks.lockStock(product.getId(),merchant.getId()).orElseThrow(() -> new BusinessRuleException("Product has no stock"));
            if(stock.getQuantity().compareTo(entry.getValue())<0)throw new BusinessRuleException("Insufficient stock for "+product.getName());
            BigDecimal lineTotal=product.getPrice().multiply(entry.getValue()).setScale(2,RoundingMode.HALF_UP);
            checkAmount(lineTotal);
            var line=new OrderItem();line.setOrder(order);line.setMerchant(merchant);line.setProduct(product);line.setProductName(product.getName());line.setUnitName(product.getUnitName());line.setUnitPrice(product.getPrice());line.setQuantity(entry.getValue());line.setDiscount(BigDecimal.ZERO);line.setLineTotal(lineTotal);items.save(line);
            stock.setQuantity(stock.getQuantity().subtract(entry.getValue()));
            saveMovement(stock,order,line,entry.getValue().negate(),MovementType.SALE,actor);
            subtotal=subtotal.add(lineTotal);
        }
        checkAmount(subtotal);order.setSubtotal(subtotal);var total=subtotal.add(order.getShippingFee());checkAmount(total);order.setTotalAmount(total);
        var link=existing.orElseGet(MerchantCustomer::new);
        if(link.getId()==null){link.setMerchant(merchant);link.setCustomer(customer);link.setFirstOrderAt(LocalDateTime.now());}
        link.setLastOrderAt(LocalDateTime.now());merchantCustomers.save(link);
        saveHistory(order,null,actor==null?"Guest order":null,actor);
        notifications.send(merchant.getUser(),order,"New order",order.getOrderNumber());
        notifications.send(customer.getUser(),order,"Order received",order.getOrderNumber());
        orders.flush();printing.enqueue(order,merchant,"ORDER",order.getId());return order;
    }
    @Transactional(readOnly=true)
    public PageResponse<OrderSummaryResponse> merchantList(String query,OrderStatus status,OrderListView view,int page,int size) {
        var visible=switch(view) {
            case ALL -> EnumSet.complementOf(EnumSet.of(OrderStatus.CANCELLED));
            case ACTIVE -> EnumSet.of(OrderStatus.NEW,OrderStatus.CONFIRMED,OrderStatus.PREPARING);
            case SHIPPING -> EnumSet.of(OrderStatus.SHIPPED,OrderStatus.DELIVERED,OrderStatus.COMPLETED);
            case PICKUP -> EnumSet.of(OrderStatus.READY_FOR_PICKUP,OrderStatus.COMPLETED);
        };
        FulfillmentType type=view==OrderListView.SHIPPING?FulfillmentType.SHIPPING:view==OrderListView.PICKUP?FulfillmentType.PICKUP:null;
        return PageResponse.from(orders.merchantOrders(current.merchant().getId(),Paging.prefix(query),status,visible,type,Paging.of(page,size)).map(this::summary));
    }
    @Transactional(readOnly=true)
    public PageResponse<OrderSummaryResponse> customerList(int page,int size) {
        return PageResponse.from(orders.findByCustomerIdAndStatusNot(current.customer().getId(),OrderStatus.CANCELLED,Paging.of(page,size)).map(this::summary));
    }
    @Transactional(readOnly=true)
    public PageResponse<OrderSummaryResponse> forCustomer(Long customerId,int page,int size) {
        return PageResponse.from(orders.findByMerchantIdAndCustomerIdAndStatusNot(current.merchant().getId(),customerId,OrderStatus.CANCELLED,Paging.of(page,size)).map(this::summary));
    }
    @Transactional(readOnly=true)
    public long newCount() { return orders.countByMerchantIdAndStatus(current.merchant().getId(),OrderStatus.NEW); }
    @Transactional(readOnly=true)
    public OrderResponse get(Long id) { return detail(accessible(id)); }
    @Transactional(readOnly=true)
    public OrderResponse adminGet(Long id) {
        if(!current.principal().isAdmin())throw new AccessDeniedException("Access denied");
        return detail(orders.findById(id).orElseThrow(()->new ResourceNotFoundException("Order not found")));
    }
    public Order accessible(Long id) {
        if(current.principal().isMerchant())return orders.findByIdAndMerchantId(id,current.merchant().getId()).orElseThrow(() -> new ResourceNotFoundException("Order not found"));
        return orders.findByIdAndCustomerId(id,current.customer().getId()).orElseThrow(() -> new ResourceNotFoundException("Order not found"));
    }
    @Transactional(readOnly=true)
    public PageResponse<OrderHistoryResponse> history(Long id,int page,int size) {
        accessible(id);return PageResponse.from(history.findByOrderId(id,Paging.of(page,size)).map(h -> new OrderHistoryResponse(h.getId(),h.getOldStatus(),h.getNewStatus(),h.getNotes(),h.getCreatedAt())));
    }
    public OrderResponse changeStatus(Long id,UpdateOrderStatusRequest request) {
        Order order=orders.lockForMerchant(id,current.merchant().getId()).orElseThrow(() -> new ResourceNotFoundException("Order not found"));
        checkVersion(order,request.version());
        if(order.getStatus()==request.status())return detail(order);
        if(!allowed(order,request.status()))throw new BusinessRuleException("Invalid status transition");
        transition(order,request.status(),request.notes());return detail(order);
    }
    public OrderResponse changeShippingFee(Long id,UpdateShippingFeeRequest request) {
        var order=orders.lockForMerchant(id,current.merchant().getId()).orElseThrow(()->new ResourceNotFoundException("Order not found"));
        checkVersion(order,request.version());
        if(order.getFulfillmentType()!=FulfillmentType.SHIPPING||!List.of(OrderStatus.NEW,OrderStatus.CONFIRMED,OrderStatus.PREPARING).contains(order.getStatus()))throw new BusinessRuleException("Shipping fee can only change before dispatch");
        if(!deliveryRequests.lockActive(id,List.of(DeliveryRequestStatus.PENDING,DeliveryRequestStatus.ACCEPTED)).isEmpty())throw new BusinessRuleException("Cancel the active delivery request before editing shipping fee");
        var total=order.getSubtotal().subtract(order.getDiscount()).add(request.shippingFee());checkAmount(total);
        var previousFee=order.getShippingFee();order.setShippingFee(request.shippingFee());order.setTotalAmount(total);
        saveHistory(order,order.getStatus(),"Shipping fee updated from "+previousFee+" to "+request.shippingFee());orders.flush();return detail(order);
    }
    public OrderResponse cancel(Long id,Long version) {
        Order order=orders.lockForCustomer(id,current.customer().getId()).orElseThrow(() -> new ResourceNotFoundException("Order not found"));
        checkVersion(order,version);
        if(order.getStatus()!=OrderStatus.NEW)throw new BusinessRuleException("Only new orders can be cancelled by the customer");
        transition(order,OrderStatus.CANCELLED,"Cancelled by customer");return detail(order);
    }
    private void transition(Order order,OrderStatus next,String notes) {
        OrderStatus previous=order.getStatus();
        if(next==OrderStatus.CANCELLED) {
            printing.cancelOrder(order.getId());
            restoreStock(order);
            shipments.findByOrderId(order.getId()).ifPresent(s->s.setDeliveryStatus(DeliveryStatus.CANCELLED));
            deliveryRequests.lockActive(order.getId(),List.of(DeliveryRequestStatus.PENDING,DeliveryRequestStatus.ACCEPTED)).forEach(request->request.setStatus(DeliveryRequestStatus.CANCELLED));
        }
        order.setStatus(next);
        if(next==OrderStatus.SHIPPED) {
            var shipment=shipments.findByOrderId(order.getId()).orElseGet(Shipment::new);shipment.setOrder(order);shipment.setDeliveryStatus(DeliveryStatus.SHIPPED);shipment.setShippedAt(LocalDateTime.now());shipment.setDeliveredAt(null);
            if(shipment.getTrackingNumber()==null)shipment.setTrackingNumber("BAB-"+UUID.randomUUID().toString().substring(0,12).toUpperCase(Locale.ROOT));shipments.save(shipment);
        }
        if(previous==OrderStatus.SHIPPED&&(next==OrderStatus.NEW||next==OrderStatus.PREPARING))shipments.findByOrderId(order.getId()).ifPresent(s->{s.setDeliveryStatus(DeliveryStatus.PENDING);s.setShippedAt(null);});
        if(next==OrderStatus.DELIVERED)shipments.findByOrderId(order.getId()).ifPresent(s -> {s.setDeliveryStatus(DeliveryStatus.DELIVERED);s.setDeliveredAt(LocalDateTime.now());});
        saveHistory(order,previous,notes);
        notifications.send(order.getCustomer().getUser(),order,"Order updated",order.getOrderNumber()+": "+next);
        notifications.send(order.getMerchant().getUser(),order,"Order updated",order.getOrderNumber()+": "+next);
        orders.flush();
    }
    public void finishByCourier(Order order) {
        if(order.getStatus()==OrderStatus.CANCELLED)throw new BusinessRuleException("Cancelled orders cannot be delivered");
        if(order.getStatus()==OrderStatus.NEW||order.getStatus()==OrderStatus.CONFIRMED)transition(order,OrderStatus.PREPARING,"Delivery office confirmed fulfillment");
        if(order.getFulfillmentType()==FulfillmentType.SHIPPING) {
            if(order.getStatus()==OrderStatus.PREPARING)transition(order,OrderStatus.SHIPPED,"Delivered by assigned office");
            if(order.getStatus()==OrderStatus.SHIPPED)transition(order,OrderStatus.DELIVERED,"Delivery confirmed by assigned office");
        } else {
            if(order.getStatus()==OrderStatus.PREPARING)transition(order,OrderStatus.READY_FOR_PICKUP,"Collected by assigned office");
            if(order.getStatus()==OrderStatus.READY_FOR_PICKUP)transition(order,OrderStatus.COMPLETED,"Delivery confirmed by assigned office");
        }
    }
    private boolean allowed(Order order,OrderStatus next) {
        var before=order.getStatus();
        if(before==OrderStatus.DELIVERED)return next==OrderStatus.COMPLETED;
        if(before==OrderStatus.COMPLETED||before==OrderStatus.CANCELLED)return false;
        var handoff=order.getFulfillmentType()==FulfillmentType.SHIPPING?OrderStatus.SHIPPED:OrderStatus.READY_FOR_PICKUP;
        boolean officePickup=Boolean.TRUE.equals(order.getMerchant().getOffersDelivery())&&order.getFulfillmentType()==FulfillmentType.PICKUP;
        if(officePickup&&next==OrderStatus.READY_FOR_PICKUP)return false;
        if(officePickup&&next==OrderStatus.COMPLETED)return true;
        if(next==OrderStatus.NEW||next==OrderStatus.PREPARING||next==handoff||next==OrderStatus.CANCELLED)return true;
        if(before==OrderStatus.NEW&&next==OrderStatus.CONFIRMED)return true; // Legacy clients.
        return before==handoff&&next==(order.getFulfillmentType()==FulfillmentType.SHIPPING?OrderStatus.DELIVERED:OrderStatus.COMPLETED);
    }
    private void checkVersion(Order order,Long version) {
        if(!Objects.equals(order.getVersion(),version))throw new ConflictException("Order changed; reload it before editing");
    }
    private void checkAmount(BigDecimal amount) {
        if(amount.compareTo(new BigDecimal("9999999999.99"))>0)throw new BusinessRuleException("Order amount exceeds the supported maximum");
    }
    private CustomerAddress resolveAddress(Customer customer,com.babala.backend.dto.order.CreateOrderRequest request) {
        if(request.shippingAddressId()!=null)return addresses.findByIdAndCustomerId(request.shippingAddressId(),customer.getId()).orElseThrow(() -> new ResourceNotFoundException("Address not found"));
        var address=new CustomerAddress();address.setCustomer(customer);address.setAddressName("Order shipping address");address.setGovernorate("Not specified");address.setCity("Not specified");address.setStreet(request.shippingAddress().trim());
        return addresses.save(address);
    }
    private void saveShippingSnapshot(Order order) {
        var a=order.getShippingAddress();var snapshot=new OrderShippingDetail();snapshot.setOrder(order);snapshot.setRecipientName(order.getCustomer().getFullName());snapshot.setRecipientPhone(order.getCustomer().getPhone());
        snapshot.setGovernorate(a.getGovernorate());snapshot.setCity(a.getCity());snapshot.setStreet(a.getStreet());snapshot.setFloorNumber(a.getFloorNumber());snapshot.setApartmentNumber(a.getApartmentNumber());snapshot.setAdditionalDetails(a.getAdditionalDetails());shippingDetails.save(snapshot);
    }
    private void saveHistory(Order order,OrderStatus previous,String notes) {
        saveHistory(order,previous,notes,current.user());
    }
    private void saveHistory(Order order,OrderStatus previous,String notes,User actor) {
        var change=new OrderStatusHistory();change.setOrder(order);change.setOldStatus(previous);change.setNewStatus(order.getStatus());change.setChangedBy(actor);change.setNotes(notes);history.save(change);
    }
    private void saveMovement(MerchantStock stock,Order order,OrderItem item,BigDecimal quantity,MovementType type) {
        saveMovement(stock,order,item,quantity,type,current.user());
    }
    private void saveMovement(MerchantStock stock,Order order,OrderItem item,BigDecimal quantity,MovementType type,User actor) {
        var movement=new InventoryMovement();movement.setMerchantStock(stock);movement.setMerchant(order.getMerchant());movement.setOrder(order);movement.setOrderItem(item);movement.setQuantityChange(quantity);movement.setMovementType(type);movement.setPerformedBy(actor);movements.save(movement);
    }
    private void restoreStock(Order order) {
        var lines=new ArrayList<>(items.findByOrderIdOrderByIdAsc(order.getId()));
        lines.sort(Comparator.comparing(line -> line.getProduct().getId()));
        for(var line:lines) {
            var stock=stocks.lockStock(line.getProduct().getId(),order.getMerchant().getId()).orElseThrow();
            stock.setQuantity(stock.getQuantity().add(line.getQuantity()));saveMovement(stock,order,line,line.getQuantity(),MovementType.RETURN);
        }
    }
    private boolean showPrices(Order order) {
        return current.principal().isMerchant()||current.principal().isAdmin()||settings.get(order.getMerchant().getId()).showProductPrices();
    }
    private OrderSummaryResponse summary(Order order) {
        return new OrderSummaryResponse(order.getId(),order.getOrderNumber(),order.getMerchant().getId(),order.getCustomer().getId(),order.getCustomer().getFullName(),order.getCustomer().getPhone(),order.getFulfillmentType(),order.getStatus(),showPrices(order)?order.getTotalAmount():null,order.getVersion(),order.getCreatedAt(),order.getTableNumber());
    }
    private OrderResponse detail(Order order) {
        boolean visible=showPrices(order);
        var lines=items.findByOrderIdOrderByIdAsc(order.getId()).stream().map(line -> new OrderItemResponse(line.getId(),line.getProduct().getId(),line.getProductName(),line.getUnitName(),line.getQuantity(),visible?line.getUnitPrice():null,visible?line.getLineTotal():null)).toList();
        String address=shippingDetails.findByOrderId(order.getId()).map(a -> String.join(", ",a.getGovernorate(),a.getCity(),a.getStreet())+(a.getFloorNumber()==null?"":" · Floor "+a.getFloorNumber())+(a.getApartmentNumber()==null?"":" · Apartment "+a.getApartmentNumber())+(a.getAdditionalDetails()==null?"":" · "+a.getAdditionalDetails())).orElse(null);
        String deliveryAddress=address;
        if(deliveryAddress==null||deliveryAddress.isBlank()){
            var fallback=addresses.findByCustomerIdAndDefaultAddressTrue(order.getCustomer().getId()).stream().findFirst();
            if(fallback.isEmpty())fallback=addresses.findByCustomerId(order.getCustomer().getId(),org.springframework.data.domain.PageRequest.of(0,1,org.springframework.data.domain.Sort.by("id"))).stream().findFirst();
            deliveryAddress=fallback.map(a->java.util.stream.Stream.of(a.getGovernorate(),a.getCity(),a.getStreet(),a.getFloorNumber()==null?null:"الدور "+a.getFloorNumber(),a.getApartmentNumber()==null?null:"الشقة "+a.getApartmentNumber(),a.getAdditionalDetails()).filter(v->v!=null&&!v.isBlank()).collect(java.util.stream.Collectors.joining("، "))).orElse(null);
        }
        return new OrderResponse(summary(order),address,order.getCustomerNotes(),visible?order.getSubtotal():null,visible?order.getDiscount():null,lines,deliveryAddress,visible?order.getShippingFee():null);
    }

}
