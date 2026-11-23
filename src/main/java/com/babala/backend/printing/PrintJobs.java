package com.babala.backend.printing;
import com.babala.backend.entity.*;
import com.babala.backend.repository.*;
import com.babala.backend.exception.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import java.time.*;
import java.util.*;
import static com.babala.backend.printing.PrintContracts.*;
@Service @RequiredArgsConstructor @Transactional
public class PrintJobs {
 private final PrintJobRepository jobs;
 private final PrintCredentials credentials;
 private final MerchantSettingRepository settings;
 private final OrderRepository orders;
 private final OrderItemRepository items;
 private final OrderShippingDetailRepository addresses;
 private final DeliveryRequestRepository deliveries;
 private final ApplicationEventPublisher events;
 public void enqueue(Order order,Merchant merchant,String type,Long source){
  if(!Boolean.TRUE.equals(settings.findByMerchantId(merchant.getId()).orElseThrow().getAutoPrintOrders()))return;
  if(jobs.existsByMerchantIdAndSourceTypeAndSourceId(merchant.getId(),type,source))return;
  var job=new PrintJob();job.setId(UUID.randomUUID().toString());job.setMerchant(merchant);job.setOrder(order);job.setSourceType(type);job.setSourceId(source);jobs.save(job);events.publishEvent(new Wake(merchant.getId()));
 }
 public void cancelDelivery(Long merchant,Long source){jobs.findByMerchantIdAndSourceTypeAndSourceId(merchant,"DELIVERY",source).ifPresent(j->{if(List.of("PENDING","FAILED","CLAIMED","PRINTING").contains(j.getStatus())){j.setStatus(j.getStatus().equals("PRINTING")?"UNCERTAIN":"CANCELLED");j.setLastError("ORDER_REASSIGNED");events.publishEvent(new Wake(merchant));}});}
 public void cancelOrder(Long order){for(var j:jobs.forCancellation(order)){j.setStatus(j.getStatus().equals("PRINTING")?"UNCERTAIN":"CANCELLED");j.setLastError("ORDER_CANCELLED");events.publishEvent(new Wake(j.getMerchant().getId()));}}
 private boolean eligible(PrintJob job){if(List.of(OrderStatus.CANCELLED,OrderStatus.COMPLETED,OrderStatus.DELIVERED).contains(job.getOrder().getStatus()))return false;if(job.getSourceType().equals("ORDER"))return job.getOrder().getMerchant().getId().equals(job.getMerchant().getId());return deliveries.findById(job.getSourceId()).filter(d->d.getDeliveryMerchant().getId().equals(job.getMerchant().getId())&&List.of(DeliveryRequestStatus.PENDING,DeliveryRequestStatus.ACCEPTED).contains(d.getStatus())).isPresent();}
 private boolean enabled(Long merchant){return Boolean.TRUE.equals(settings.findByMerchantId(merchant).orElseThrow().getAutoPrintOrders());}
 private PrintContracts.Job info(PrintJob j,PrintContracts.Device d){boolean same=Objects.equals(j.getDeviceId(),d.id())&&Objects.equals(j.getDeviceEpoch(),d.epoch());return new PrintContracts.Job(j.getId(),j.getOrder().getOrderNumber(),j.getSourceType(),j.getStatus(),same?j.getLease():null,j.getNextAttemptAt(),j.getLastError());}
 @Transactional(readOnly=true) public Sync sync(PrintContracts.Device d){var pending=jobs.pending(d.merchant(),List.of("PENDING","FAILED","CLAIMED","PRINTING"),PageRequest.of(0,50)).stream().map(j->info(j,d)).toList();var uncertain=jobs.pending(d.merchant(),List.of("UNCERTAIN"),PageRequest.of(0,10)).stream().map(j->info(j,d)).toList();return new Sync(enabled(d.merchant()),pending,uncertain);}
 @Transactional(readOnly=true) public PrintContracts.Job status(PrintContracts.Device d,String id){return info(jobs.findByIdAndMerchantId(id,d.merchant()).orElseThrow(()->new ResourceNotFoundException("Print job not found")),d);}
 private PrintJob locked(PrintContracts.Device d,String id){var initial=jobs.findByIdAndMerchantId(id,d.merchant()).orElseThrow(()->new ResourceNotFoundException("Print job not found"));orders.lockForDelivery(initial.getOrder().getId()).orElseThrow();return jobs.locked(id,d.merchant()).orElseThrow();}
 public Claim claim(PrintContracts.Device principal,String id){
  credentials.lock(principal);settings.lockForPrinting(principal.merchant()).orElseThrow();if(!enabled(principal.merchant()))throw new ResponseStatusException(HttpStatus.CONFLICT,"Automatic printing is disabled");
  var job=locked(principal,id);var now=Instant.now();
  if(!eligible(job)){if(!job.getStatus().equals("SPOOLED")){job.setStatus(job.getStatus().equals("PRINTING")?"UNCERTAIN":"CANCELLED");job.setLastError("ORDER_UNAVAILABLE");}jobs.flush();return new Claim(info(job,principal),null);}
  if(job.getStatus().equals("CLAIMED")&&job.getLeaseExpiresAt()!=null&&job.getLeaseExpiresAt().isAfter(now)&&Objects.equals(job.getDeviceId(),principal.id())&&Objects.equals(job.getDeviceEpoch(),principal.epoch()))return new Claim(info(job,principal),receipt(job));
  boolean available=List.of("PENDING","FAILED").contains(job.getStatus())||job.getStatus().equals("CLAIMED")&&job.getLeaseExpiresAt()!=null&&!job.getLeaseExpiresAt().isAfter(now);
  if(!available||job.getNextAttemptAt().isAfter(now))throw new ConflictException("Print job is not available");
  job.setStatus("CLAIMED");job.setDeviceId(principal.id());job.setDeviceEpoch(principal.epoch());job.setLease(UUID.randomUUID().toString());job.setLeaseExpiresAt(now.plusSeconds(90));job.setAttempts(Math.min(job.getAttempts()+1,1000000));jobs.flush();return new Claim(info(job,principal),receipt(job));
 }
 private void lease(PrintJob j,PrintContracts.Device d,String lease){if(!Objects.equals(j.getDeviceId(),d.id())||!Objects.equals(j.getDeviceEpoch(),d.epoch())||!Objects.equals(j.getLease(),lease))throw new ConflictException("Print lease is no longer valid");}
 public PrintContracts.Job begin(PrintContracts.Device d,String id,String lease){
  credentials.lock(d);settings.lockForPrinting(d.merchant()).orElseThrow();if(!enabled(d.merchant()))throw new ConflictException("Automatic printing is disabled");var j=locked(d,id);lease(j,d,lease);
  if(!j.getStatus().equals("CLAIMED")||j.getLeaseExpiresAt()==null||!j.getLeaseExpiresAt().isAfter(Instant.now())||!eligible(j))throw new ConflictException("Print job cannot start");
  j.setStatus("PRINTING");j.setLeaseExpiresAt(null);jobs.flush();return info(j,d);
 }
 public PrintContracts.Job result(PrintContracts.Device d,String id,Result input){
  credentials.lock(d);var j=locked(d,id);lease(j,d,input.lease());
  if(j.getStatus().equals(input.status()))return info(j,d);
  if(input.status().equals("FAILED")){if(!j.getStatus().equals("CLAIMED"))throw new ConflictException("Printing outcome requires review");j.setNextAttemptAt(Instant.now().plusSeconds(Math.min(300,10L*(1L<<Math.min(j.getAttempts(),5)))));}
  else if(!List.of("PRINTING","UNCERTAIN").contains(j.getStatus()))throw new ConflictException("Print job was not started");
  j.setStatus(input.status());j.setLastError(input.errorCode());jobs.flush();return info(j,d);
 }
 private Receipt receipt(PrintJob j){
  var o=j.getOrder();boolean delivery=j.getSourceType().equals("DELIVERY");var request=delivery?deliveries.findById(j.getSourceId()).orElseThrow():null;
  String address=addresses.findByOrderId(o.getId()).map(a->join(a.getGovernorate(),a.getCity(),a.getStreet(),a.getFloorNumber(),a.getApartmentNumber(),a.getAdditionalDetails())).orElse(null);
  String pickup=delivery?join(o.getMerchant().getGovernorate(),o.getMerchant().getCity(),o.getMerchant().getStreet(),o.getMerchant().getFloorNumber(),o.getMerchant().getApartmentNumber()):null;
  var lines=delivery?List.<Line>of():items.findByOrderIdOrderByIdAsc(o.getId()).stream().map(i->new Line(i.getProductName(),i.getUnitName(),i.getQuantity(),i.getUnitPrice(),i.getLineTotal())).toList();
  return new Receipt(j.getId(),o.getOrderNumber(),j.getMerchant().getBusinessName(),delivery?o.getMerchant().getBusinessName():null,delivery?"SHIPPING":o.getFulfillmentType().name(),o.getTableNumber(),o.getCustomer().getFullName(),o.getCustomer().getPhone(),delivery?request.getDestination():address,pickup,delivery?request.getNotes():o.getCustomerNotes(),delivery?null:o.getSubtotal(),delivery?null:o.getDiscount(),delivery?null:o.getShippingFee(),o.getTotalAmount(),o.getVersion(),Instant.now(),lines);
 }
 private String join(String... parts){return java.util.Arrays.stream(parts).filter(s->s!=null&&!s.isBlank()&&!s.equals("Not specified")).collect(java.util.stream.Collectors.joining("، "));}
}
