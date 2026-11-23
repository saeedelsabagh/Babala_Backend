package com.babala.backend.service;
import com.babala.backend.entity.*;
import com.babala.backend.repository.*;
import com.babala.backend.dto.api.*;
import com.babala.backend.exception.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;

@Service @RequiredArgsConstructor @Transactional
public class DeliveryRequestService {
    private static final List<DeliveryRequestStatus> ACTIVE=List.of(DeliveryRequestStatus.PENDING,DeliveryRequestStatus.ACCEPTED);
    private final DeliveryRequestRepository requests;
    private final DeliveryRequestTransferRepository transfers;
    private final OrderRepository orders;
    private final MerchantRepository merchants;
    private final CurrentUserService current;
    private final OrderService orderService;
    private final NotificationService notifications;
    private final com.babala.backend.printing.PrintJobs printing;

    @Transactional(readOnly=true)
    public PageResponse<MerchantResponse> offices(String query,int page,int size) {
        return PageResponse.from(merchants.deliveryOffices(current.merchant().getId(),Paging.prefix(query),Paging.of(page,size)).map(MerchantService::response));
    }
    public DeliveryRequestResponse create(Long orderId,CreateDeliveryRequest input) {
        Long sender=current.merchant().getId();
        var order=orders.lockForMerchant(orderId,sender).orElseThrow(()->new ResourceNotFoundException("Order not found"));
        if(List.of(OrderStatus.CANCELLED,OrderStatus.DELIVERED,OrderStatus.COMPLETED).contains(order.getStatus()))throw new BusinessRuleException("Finished orders cannot request delivery");
        if(order.getFulfillmentType()==FulfillmentType.DINE_IN)throw new BusinessRuleException("Dine-in orders cannot request delivery");
        if(sender.equals(input.deliveryMerchantId()))throw new BusinessRuleException("Choose another merchant for delivery");
        var office=merchants.findById(input.deliveryMerchantId()).filter(m->Boolean.TRUE.equals(m.getOffersDelivery())&&Boolean.TRUE.equals(m.getActive())&&m.getDeletedAt()==null&&Boolean.TRUE.equals(m.getUser().getActive())&&m.getUser().getDeletedAt()==null)
            .orElseThrow(()->new ResourceNotFoundException("Delivery office not available"));
        // Every writer locks the order first, serializing duplicate dispatch and cancellation.
        if(!requests.lockActive(orderId,ACTIVE).isEmpty())throw new ConflictException("An active delivery request already exists for this order");
        var request=new DeliveryRequest();request.setOrder(order);request.setDeliveryMerchant(office);request.setDestination(input.destination().trim());
        request.setNotes(input.notes()==null?null:input.notes().trim());requests.saveAndFlush(request);
        printing.enqueue(order,office,"DELIVERY",request.getId());
        notifications.send(office.getUser(),order,"Delivery requested",order.getOrderNumber());
        return response(request);
    }
    @Transactional(readOnly=true)
    public DeliveryRequestResponse incomingById(Long id) {
        var request=requests.findById(id).filter(r->r.getDeliveryMerchant().getId().equals(current.merchant().getId()))
            .orElseThrow(()->new ResourceNotFoundException("Delivery request not found"));
        return response(request);
    }
    @Transactional(readOnly=true)
    public PageResponse<DeliveryRequestResponse> incoming(int page,int size) {
        return PageResponse.from(requests.findByDeliveryMerchantIdAndStatusNot(current.merchant().getId(),DeliveryRequestStatus.CANCELLED,Paging.of(page,size)).map(this::response));
    }
    @Transactional(readOnly=true)
    public PageResponse<DeliveryRequestResponse> forBusinessCustomer(Long sender,int page,int size){Long office=current.merchant().getId();if(!requests.existsByDeliveryMerchantIdAndOrderMerchantId(office,sender))throw new ResourceNotFoundException("Business customer not found");return PageResponse.from(requests.findByDeliveryMerchantIdAndOrderMerchantIdAndStatusNot(office,sender,DeliveryRequestStatus.CANCELLED,Paging.of(page,size)).map(this::response));}
    @Transactional(readOnly=true)
    public PageResponse<DeliveryRequestResponse> forOrder(Long orderId,int page,int size) {
        orders.findByIdAndMerchantId(orderId,current.merchant().getId()).orElseThrow(()->new ResourceNotFoundException("Order not found"));
        return PageResponse.from(requests.findByOrderIdAndStatusNot(orderId,DeliveryRequestStatus.CANCELLED,Paging.of(page,size)).map(this::response));
    }
    @Transactional(readOnly=true)
    public long pendingCount() { return requests.countByDeliveryMerchantIdAndStatus(current.merchant().getId(),DeliveryRequestStatus.PENDING); }
    public DeliveryRequestResponse status(Long id,DeliveryStatusRequest input) {
        Long merchantId=current.merchant().getId();
        var existing=requests.findById(id).orElseThrow(()->new ResourceNotFoundException("Delivery request not found"));
        boolean sender=existing.getOrder().getMerchant().getId().equals(merchantId),recipient=existing.getDeliveryMerchant().getId().equals(merchantId);
        if(!sender&&!recipient)throw new ResourceNotFoundException("Delivery request not found");
        var order=orders.lockForDelivery(existing.getOrder().getId()).orElseThrow(()->new ResourceNotFoundException("Order not found"));
        var request=requests.lockRequest(id).orElseThrow(()->new ResourceNotFoundException("Delivery request not found"));
        if(!Objects.equals(request.getVersion(),input.version()))throw new ConflictException("Delivery request changed; reload it before editing");
        var before=request.getStatus();var next=input.status();
        boolean allowed=sender&&next==DeliveryRequestStatus.CANCELLED&&ACTIVE.contains(before)
            ||recipient&&before==DeliveryRequestStatus.PENDING&&(next==DeliveryRequestStatus.ACCEPTED||next==DeliveryRequestStatus.REJECTED)
            ||recipient&&before==DeliveryRequestStatus.ACCEPTED&&next==DeliveryRequestStatus.COMPLETED;
        if(!allowed||order.getStatus()==OrderStatus.CANCELLED)throw new BusinessRuleException("Invalid delivery status transition");
        request.setStatus(next);
        if(next==DeliveryRequestStatus.CANCELLED||next==DeliveryRequestStatus.REJECTED)printing.cancelDelivery(request.getDeliveryMerchant().getId(),id);
        if(next==DeliveryRequestStatus.COMPLETED)orderService.finishByCourier(order);
        notifications.send(sender?request.getDeliveryMerchant().getUser():order.getMerchant().getUser(),order,"Delivery updated",order.getOrderNumber());
        requests.flush();return response(request);
    }
    public DeliveryRequestResponse forward(Long id,ForwardDeliveryRequest input) {
        var office=current.merchant();
        var existing=requests.findById(id).filter(r->r.getDeliveryMerchant().getId().equals(office.getId())).orElseThrow(()->new ResourceNotFoundException("Delivery request not found"));
        var order=orders.lockForDelivery(existing.getOrder().getId()).orElseThrow(()->new ResourceNotFoundException("Order not found"));
        var request=requests.lockRequest(id).orElseThrow(()->new ResourceNotFoundException("Delivery request not found"));
        if(!request.getDeliveryMerchant().getId().equals(office.getId()))throw new ResourceNotFoundException("Delivery request not found");
        if(!Objects.equals(request.getVersion(),input.version()))throw new ConflictException("Delivery request changed; reload it before editing");
        if(!ACTIVE.contains(request.getStatus())||List.of(OrderStatus.CANCELLED,OrderStatus.DELIVERED,OrderStatus.COMPLETED).contains(order.getStatus()))throw new BusinessRuleException("Finished orders cannot request delivery");
        if(input.deliveryMerchantId().equals(office.getId())||input.deliveryMerchantId().equals(order.getMerchant().getId())||transfers.participated(id,input.deliveryMerchantId()))throw new BusinessRuleException("Choose a delivery office outside the previous delivery route");
        var target=merchants.findById(input.deliveryMerchantId()).filter(m->Boolean.TRUE.equals(m.getOffersDelivery())&&Boolean.TRUE.equals(m.getActive())&&m.getDeletedAt()==null&&Boolean.TRUE.equals(m.getUser().getActive())&&m.getUser().getDeletedAt()==null).orElseThrow(()->new ResourceNotFoundException("Delivery office not available"));
        var transfer=new DeliveryRequestTransfer();transfer.setDeliveryRequest(request);transfer.setFromMerchant(office);transfer.setToMerchant(target);transfers.save(transfer);
        printing.cancelDelivery(office.getId(),id);
        request.setForwardedByMerchant(office);request.setDeliveryMerchant(target);request.setStatus(DeliveryRequestStatus.PENDING);request.setDestination(input.destination().trim());
        if(input.notes()!=null)request.setNotes(input.notes().trim());
        requests.flush();printing.enqueue(order,target,"DELIVERY",id);notifications.send(target.getUser(),order,"Delivery requested",order.getOrderNumber());notifications.send(order.getMerchant().getUser(),order,"Delivery updated",order.getOrderNumber());
        return response(request);
    }
    private DeliveryRequestResponse response(DeliveryRequest request) {
        var order=request.getOrder();var sender=order.getMerchant();var office=request.getDeliveryMerchant();
        String pickup=String.join("، ",java.util.stream.Stream.of(sender.getGovernorate(),sender.getCity(),sender.getStreet(),sender.getFloorNumber(),sender.getApartmentNumber()).filter(v->v!=null&&!v.isBlank()).toList());
        return new DeliveryRequestResponse(request.getId(),order.getId(),order.getOrderNumber(),sender.getId(),sender.getBusinessName(),sender.getPhone(),pickup,
            office.getId(),office.getBusinessName(),office.getPhone(),order.getCustomer().getFullName(),order.getCustomer().getPhone(),
            request.getDestination(),request.getNotes(),request.getStatus(),request.getVersion(),request.getCreatedAt(),order.getTotalAmount(),request.getForwardedByMerchant()==null?null:request.getForwardedByMerchant().getBusinessName());
    }
}
