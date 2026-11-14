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
    public OrderResponse create(com.babala.backend.dto.order.CreateOrderRequest request) {
        Customer customer=current.customer();
        if(request.customerId()!=null&&!request.customerId().equals(customer.getId()))throw new AccessDeniedException("You can only order for yourself");
        // Serialize this customer's first relationship/address creation across simultaneous requests.
        customer=customers.lockById(customer.getId()).orElseThrow();
        Merchant merchant=merchants.active(request.merchantId());
        SettingsResponse policy=settings.get(merchant.getId());
        if(!policy.acceptsOrders())throw new BusinessRuleException("Merchant is not accepting orders");
        if(request.fulfillmentType()==FulfillmentType.SHIPPING&&!policy.allowsShipping())throw new BusinessRuleException("Shipping is not available");
        if(request.fulfillmentType()==FulfillmentType.PICKUP&&!policy.allowsPickup())throw new BusinessRuleException("Pickup is not available");
        var existing=merchantCustomers.findByMerchantIdAndCustomerId(merchant.getId(),customer.getId());
        if(existing.isPresent()&&Boolean.TRUE.equals(existing.get().getBlocked()))throw new AccessDeniedException("Ordering is disabled for this customer at this merchant");
        Order order=new Order();order.setMerchant(merchant);order.setCustomer(customer);order.setOrderNumber("ORD-"+UUID.randomUUID().toString().replace("-", "").substring(0,24).toUpperCase(Locale.ROOT));
        order.setStatus(OrderStatus.NEW);order.setFulfillmentType(request.fulfillmentType());order.setCustomerNotes(request.customerNotes());
        if(request.fulfillmentType()==FulfillmentType.SHIPPING)order.setShippingAddress(resolveAddress(customer,request));
        order.setSubtotal(BigDecimal.ZERO);order.setDiscount(BigDecimal.ZERO);order.setTotalAmount(BigDecimal.ZERO);orders.save(order);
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
            saveMovement(stock,order,line,entry.getValue().negate(),MovementType.SALE);
            subtotal=subtotal.add(lineTotal);
        }
        checkAmount(subtotal);order.setSubtotal(subtotal);order.setTotalAmount(subtotal);
        var link=existing.orElseGet(MerchantCustomer::new);
        if(link.getId()==null){link.setMerchant(merchant);link.setCustomer(customer);link.setFirstOrderAt(LocalDateTime.now());}
        link.setLastOrderAt(LocalDateTime.now());merchantCustomers.save(link);
        saveHistory(order,null,null);
        notifications.send(merchant.getUser(),order,"New order",order.getOrderNumber());
        notifications.send(customer.getUser(),order,"Order received",order.getOrderNumber());
        orders.flush();return detail(order);
    }
    @Transactional(readOnly=true)
    public PageResponse<OrderSummaryResponse> merchantList(String query,OrderStatus status,OrderListView view,int page,int size) {
        var visible=switch(view) {
            case ALL -> EnumSet.allOf(OrderStatus.class);
            case ACTIVE -> EnumSet.of(OrderStatus.NEW,OrderStatus.CONFIRMED,OrderStatus.PREPARING,OrderStatus.CANCELLED);
            case SHIPPING -> EnumSet.of(OrderStatus.SHIPPED,OrderStatus.DELIVERED,OrderStatus.COMPLETED);
            case PICKUP -> EnumSet.of(OrderStatus.READY_FOR_PICKUP,OrderStatus.COMPLETED);
        };
        FulfillmentType type=view==OrderListView.SHIPPING?FulfillmentType.SHIPPING:view==OrderListView.PICKUP?FulfillmentType.PICKUP:null;
        return PageResponse.from(orders.merchantOrders(current.merchant().getId(),Paging.prefix(query),status,visible,type,Paging.of(page,size)).map(this::summary));
    }
    @Transactional(readOnly=true)
    public PageResponse<OrderSummaryResponse> customerList(int page,int size) {
        return PageResponse.from(orders.findByCustomerId(current.customer().getId(),Paging.of(page,size)).map(this::summary));
    }
    @Transactional(readOnly=true)
    public PageResponse<OrderSummaryResponse> forCustomer(Long customerId,int page,int size) {
        return PageResponse.from(orders.findByMerchantIdAndCustomerId(current.merchant().getId(),customerId,Paging.of(page,size)).map(this::summary));
    }
    @Transactional(readOnly=true)
    public OrderResponse get(Long id) { return detail(accessible(id)); }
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
    public OrderResponse cancel(Long id,Long version) {
        Order order=orders.lockForCustomer(id,current.customer().getId()).orElseThrow(() -> new ResourceNotFoundException("Order not found"));
        checkVersion(order,version);
        if(order.getStatus()!=OrderStatus.NEW)throw new BusinessRuleException("Only new orders can be cancelled by the customer");
        transition(order,OrderStatus.CANCELLED,"Cancelled by customer");return detail(order);
    }
    private void transition(Order order,OrderStatus next,String notes) {
        OrderStatus previous=order.getStatus();
        if(next==OrderStatus.CANCELLED)restoreStock(order);
        order.setStatus(next);
        if(next==OrderStatus.SHIPPED) {
            var shipment=new Shipment();shipment.setOrder(order);shipment.setDeliveryStatus(DeliveryStatus.SHIPPED);shipment.setShippedAt(LocalDateTime.now());
            shipment.setTrackingNumber("BAB-"+UUID.randomUUID().toString().substring(0,12).toUpperCase(Locale.ROOT));shipments.save(shipment);
        }
        if(next==OrderStatus.DELIVERED)shipments.findByOrderId(order.getId()).ifPresent(s -> {s.setDeliveryStatus(DeliveryStatus.DELIVERED);s.setDeliveredAt(LocalDateTime.now());});
        saveHistory(order,previous,notes);
        notifications.send(order.getCustomer().getUser(),order,"Order updated",order.getOrderNumber()+": "+next);
        notifications.send(order.getMerchant().getUser(),order,"Order updated",order.getOrderNumber()+": "+next);
        orders.flush();
    }
    private boolean allowed(Order order,OrderStatus next) {
        return switch(order.getStatus()) {
            case NEW -> next==OrderStatus.CONFIRMED||next==OrderStatus.PREPARING||next==OrderStatus.CANCELLED;
            case CONFIRMED -> next==OrderStatus.PREPARING||next==OrderStatus.CANCELLED;
            case PREPARING -> next==OrderStatus.CANCELLED||(order.getFulfillmentType()==FulfillmentType.SHIPPING?next==OrderStatus.SHIPPED:next==OrderStatus.READY_FOR_PICKUP);
            case READY_FOR_PICKUP -> next==OrderStatus.COMPLETED||next==OrderStatus.CANCELLED;
            case SHIPPED -> next==OrderStatus.DELIVERED;
            case DELIVERED -> next==OrderStatus.COMPLETED;
            default -> false;
        };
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
        var a=order.getShippingAddress();var snapshot=new OrderShippingDetail();snapshot.setOrder(order);snapshot.setRecipientName(order.getCustomer().getFullName());snapshot.setRecipientPhone(order.getCustomer().getUser().getPhone());
        snapshot.setGovernorate(a.getGovernorate());snapshot.setCity(a.getCity());snapshot.setStreet(a.getStreet());snapshot.setFloorNumber(a.getFloorNumber());snapshot.setApartmentNumber(a.getApartmentNumber());snapshot.setAdditionalDetails(a.getAdditionalDetails());shippingDetails.save(snapshot);
    }
    private void saveHistory(Order order,OrderStatus previous,String notes) {
        var change=new OrderStatusHistory();change.setOrder(order);change.setOldStatus(previous);change.setNewStatus(order.getStatus());change.setChangedBy(current.user());change.setNotes(notes);history.save(change);
    }
    private void saveMovement(MerchantStock stock,Order order,OrderItem item,BigDecimal quantity,MovementType type) {
        var movement=new InventoryMovement();movement.setMerchantStock(stock);movement.setMerchant(order.getMerchant());movement.setOrder(order);movement.setOrderItem(item);movement.setQuantityChange(quantity);movement.setMovementType(type);movement.setPerformedBy(current.user());movements.save(movement);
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
        return current.principal().isMerchant()||settings.get(order.getMerchant().getId()).showProductPrices();
    }
    private OrderSummaryResponse summary(Order order) {
        return new OrderSummaryResponse(order.getId(),order.getOrderNumber(),order.getMerchant().getId(),order.getCustomer().getId(),order.getCustomer().getFullName(),order.getCustomer().getUser().getPhone(),order.getFulfillmentType(),order.getStatus(),showPrices(order)?order.getTotalAmount():null,order.getVersion(),order.getCreatedAt());
    }
    private OrderResponse detail(Order order) {
        boolean visible=showPrices(order);
        var lines=items.findByOrderIdOrderByIdAsc(order.getId()).stream().map(line -> new OrderItemResponse(line.getId(),line.getProduct().getId(),line.getProductName(),line.getUnitName(),line.getQuantity(),visible?line.getUnitPrice():null,visible?line.getLineTotal():null)).toList();
        String address=shippingDetails.findByOrderId(order.getId()).map(a -> String.join(", ",a.getGovernorate(),a.getCity(),a.getStreet())+(a.getFloorNumber()==null?"":" · Floor "+a.getFloorNumber())+(a.getApartmentNumber()==null?"":" · Apartment "+a.getApartmentNumber())+(a.getAdditionalDetails()==null?"":" · "+a.getAdditionalDetails())).orElse(null);
        return new OrderResponse(summary(order),address,order.getCustomerNotes(),visible?order.getSubtotal():null,visible?order.getDiscount():null,lines);
    }

}
