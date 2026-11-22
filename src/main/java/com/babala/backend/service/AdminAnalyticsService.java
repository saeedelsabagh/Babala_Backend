package com.babala.backend.service;
import com.babala.backend.dto.api.*;
import com.babala.backend.dto.api.AdminAnalyticsDto.*;
import com.babala.backend.repository.*;
import com.babala.backend.exception.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.PageRequest;
import java.math.BigDecimal;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service @RequiredArgsConstructor @Transactional(readOnly=true)
public class AdminAnalyticsService {
 private final UserRepository users;
 private final CustomerRepository customers;
 private final MerchantRepository merchants;
 private final ProductRepository products;
 private final ComplaintRepository complaints;
 private final DeliveryRequestRepository deliveries;
 private final CustomerAddressRepository addresses;
 private final AdminAnalyticsRepository reports;
 private final MerchantStockRepository stocks;
 public Overview overview() {
  return new Overview(users.count(),users.countAdministrators(),customers.count(),merchants.count(),merchants.countByOffersDeliveryTrue(),products.count(),reports.count(),deliveries.count(),complaints.count(),reports.platformSales(),statusMap(reports.orderStatuses()),statusMap(reports.complaintStatuses()));
 }
 private Map<String,Long> statusMap(List<AdminAnalyticsRepository.StatusCount> counts){return counts.stream().collect(Collectors.toMap(AdminAnalyticsRepository.StatusCount::getStatus,AdminAnalyticsRepository.StatusCount::getTotal));}
 public PageResponse<Account> accounts(String query,String type,int page,int size) {
  if(!Set.of("","CUSTOMER","MERCHANT","DELIVERY","ADMIN","SUPER_ADMIN").contains(type))throw new BusinessRuleException("Invalid account type");
  return PageResponse.from(users.adminSearch(Paging.prefix(query),type,Paging.of(page,size)).map(user->{
   var roles=users.securityById(user.getId());String role=roles.stream().map(AccountSecurityView::getRoleName).filter(Objects::nonNull).sorted(Comparator.comparingInt(name->name.equals("SUPER_ADMIN")?0:name.equals("ADMIN")?1:2)).findFirst().orElse("UNKNOWN");
   String name=user.getDisplayName(),kind=role;Long profileId=null;
   if(role.equals("MERCHANT")){var merchant=merchants.findByUserId(user.getId()).orElseThrow();name=merchant.getBusinessName();profileId=merchant.getId();if(Boolean.TRUE.equals(merchant.getOffersDelivery()))kind="DELIVERY";}
   if(role.equals("CUSTOMER")){var customer=customers.findByUserId(user.getId()).orElseThrow();name=customer.getFullName();profileId=customer.getId();}
   return new Account(user.getId(),name,user.getEmail(),user.getPhone(),role,kind,profileId,Boolean.TRUE.equals(user.getActive())&&user.getDeletedAt()==null,user.getCreatedAt());
  }));
 }
 public PageResponse<AdminAnalyticsDto.Customer> customers(String query,int page,int size) {
  var result=customers.adminSearch(Paging.prefix(query),Paging.of(page,size));
  var totals=result.isEmpty()?Map.<Long,AdminAnalyticsRepository.Aggregate>of():aggregateMap(reports.customerTotals(result.map(com.babala.backend.entity.Customer::getId).getContent()));
  return PageResponse.from(result.map(customer->customer(customer,totals.get(customer.getId()))));
 }
 public AdminAnalyticsDto.Customer customer(Long id) {var customer=customers.findById(id).orElseThrow(()->new ResourceNotFoundException("Customer not found"));return customer(customer,reports.customerTotals(List.of(id)).stream().findFirst().orElse(null));}
 private AdminAnalyticsDto.Customer customer(com.babala.backend.entity.Customer customer,AdminAnalyticsRepository.Aggregate aggregate){var user=customer.getUser();return new AdminAnalyticsDto.Customer(customer.getId(),user==null?null:user.getId(),customer.getFullName(),user==null?null:user.getEmail(),customer.getPhone(),user==null?null:user.getBackupPhone(),user==null||Boolean.TRUE.equals(user.getActive())&&user.getDeletedAt()==null,user!=null&&Boolean.TRUE.equals(user.getVerified()),customer.getCreatedAt(),user==null?null:user.getLastLoginAt(),totals(aggregate));}
 public PageResponse<AdminAnalyticsDto.Merchant> merchants(String query,Boolean delivery,int page,int size){
  var result=merchants.adminSearch(Paging.prefix(query),delivery,Paging.of(page,size));
  var totals=result.isEmpty()?Map.<Long,AdminAnalyticsRepository.Aggregate>of():aggregateMap(reports.merchantTotals(result.map(com.babala.backend.entity.Merchant::getId).getContent()));
  return PageResponse.from(result.map(merchant->merchant(merchant,totals.get(merchant.getId()))));
 }
 public AdminAnalyticsDto.Merchant merchant(Long id){var merchant=merchants.findById(id).orElseThrow(()->new ResourceNotFoundException("Merchant not found"));return merchant(merchant,reports.merchantTotals(List.of(id)).stream().findFirst().orElse(null),true);}
 private AdminAnalyticsDto.Merchant merchant(com.babala.backend.entity.Merchant merchant,AdminAnalyticsRepository.Aggregate aggregate){return merchant(merchant,aggregate,false);}
 private AdminAnalyticsDto.Merchant merchant(com.babala.backend.entity.Merchant merchant,AdminAnalyticsRepository.Aggregate aggregate,boolean detail){var user=merchant.getUser();String address=java.util.stream.Stream.of(merchant.getGovernorate(),merchant.getCity(),merchant.getStreet(),merchant.getFloorNumber(),merchant.getApartmentNumber(),merchant.getAdditionalDetails()).filter(Objects::nonNull).collect(Collectors.joining("، "));return new AdminAnalyticsDto.Merchant(merchant.getId(),user.getId(),merchant.getBusinessName(),merchant.getMerchantCode(),user.getEmail(),merchant.getPhone(),user.getPhone(),user.getBackupPhone(),address,Boolean.TRUE.equals(merchant.getOffersDelivery()),Boolean.TRUE.equals(merchant.getActive())&&merchant.getDeletedAt()==null&&Boolean.TRUE.equals(user.getActive())&&user.getDeletedAt()==null,Boolean.TRUE.equals(user.getVerified()),merchant.getCreatedAt(),user.getLastLoginAt(),totals(aggregate),products.countByMerchantId(merchant.getId()),deliveries.countIncomingOrders(merchant.getId()),user.getDisplayName(),detail?merchant.getDescription():null,detail?payments(merchant):Map.of());}
 private Map<String,String> payments(com.babala.backend.entity.Merchant merchant){var result=new LinkedHashMap<String,String>();String[][] fields={{"اسم البنك",merchant.getBankName()},{"صاحب الحساب",merchant.getAccountHolder()},{"رقم الحساب",merchant.getBankAccount()},{"IBAN",merchant.getIban()},{"إنستا باي",merchant.getInstapayAddress()},{"فودافون كاش",merchant.getVodafoneCash()},{"محفظة أخرى",merchant.getWalletName()},{"رقم المحفظة",merchant.getWalletNumber()}};for(var field:fields)if(field[1]!=null&&!field[1].isBlank())result.put(field[0],field[1]);return result;}
 private Map<Long,AdminAnalyticsRepository.Aggregate> aggregateMap(List<AdminAnalyticsRepository.Aggregate> rows){return rows.stream().collect(Collectors.toMap(AdminAnalyticsRepository.Aggregate::getOwnerId,Function.identity()));}
 private Totals totals(AdminAnalyticsRepository.Aggregate row){return row==null?new Totals(0,0,BigDecimal.ZERO,null,null,0):new Totals(row.getOrderCount(),row.getCancelledOrderCount(),row.getTotalAmount(),row.getMinAmount(),row.getMaxAmount(),row.getPartnerCount());}
 public PageResponse<Partner> customerMerchants(Long id,int page,int size){customer(id);Paging.of(page,size);return PageResponse.from(reports.customerMerchants(id,PageRequest.of(page,size)).map(row->new Partner(row.getOwnerId(),row.getName(),row.getCode(),totals(row))));}
 public PageResponse<Partner> merchantCustomers(Long id,int page,int size){merchant(id);Paging.of(page,size);return PageResponse.from(reports.merchantCustomers(id,PageRequest.of(page,size)).map(row->new Partner(row.getOwnerId(),row.getName(),row.getCode(),totals(row))));}
 public PageResponse<AdminAnalyticsDto.Order> orders(Long merchant,Long customer,com.babala.backend.entity.OrderStatus status,String query,int page,int size){if(merchant!=null)merchant(merchant);if(customer!=null)customer(customer);return PageResponse.from(reports.searchOrders(merchant,customer,status,Paging.prefix(query),Paging.of(page,size)).map(order->new AdminAnalyticsDto.Order(order.getId(),order.getOrderNumber(),order.getMerchant().getId(),order.getMerchant().getBusinessName(),order.getCustomer().getId(),order.getCustomer().getFullName(),order.getCustomer().getUser().getPhone(),order.getFulfillmentType().name(),order.getStatus().name(),order.getTotalAmount(),order.getCreatedAt())));}
 public PageResponse<AddressResponse> addresses(Long id,int page,int size){customer(id);return PageResponse.from(addresses.findByCustomerId(id,Paging.of(page,size)).map(AddressService::response));}
 public PageResponse<Partner> deliveryPartners(Long merchant,Long customer,String direction,int page,int size){
  Paging.of(page,size);var paging=PageRequest.of(page,size);
  org.springframework.data.domain.Page<AdminAnalyticsRepository.Partner> result;
  if(customer!=null){customer(customer);result=reports.customerDeliveryPartners(customer,paging);}
  else {merchant(merchant);if(!Set.of("incoming","outgoing").contains(direction))throw new BusinessRuleException("Invalid delivery direction");result=direction.equals("incoming")?reports.incomingPartners(merchant,paging):reports.outgoingPartners(merchant,paging);}
  return PageResponse.from(result.map(row->new Partner(row.getOwnerId(),row.getName(),row.getCode(),totals(row))));
 }
 public PageResponse<ComplaintResponse> complaints(Long merchant,Long customer,int page,int size){if(merchant!=null)merchant(merchant);if(customer!=null)customer(customer);return PageResponse.from(complaints.adminSearch(merchant,customer,Paging.of(page,size)).map(c->new ComplaintResponse(c.getId(),c.getMerchant().getId(),c.getCustomer().getId(),c.getCustomer().getFullName(),c.getSubject(),c.getMessage(),c.getStatus(),c.getVersion(),c.getCreatedAt())));}
 public PageResponse<ProductResponse> products(Long merchant,String query,int page,int size){merchant(merchant);return PageResponse.from(products.search(merchant,Paging.prefix(query),Paging.of(page,size)).map(product->{var stock=stocks.findByProductIdAndMerchantId(product.getId(),merchant).orElse(null);return new ProductResponse(product.getId(),product.getCategory()==null?null:product.getCategory().getId(),product.getName(),product.getSku(),product.getDescription(),product.getUnitName(),product.getPrice(),stock==null?BigDecimal.ZERO:stock.getQuantity(),product.getAvailable(),stock==null?null:stock.getVersion(),product.getLowStockThreshold());}));}
}
