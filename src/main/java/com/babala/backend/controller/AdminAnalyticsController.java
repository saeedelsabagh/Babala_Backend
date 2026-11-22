package com.babala.backend.controller;
import com.babala.backend.dto.api.*;
import com.babala.backend.dto.api.AdminAnalyticsDto.*;
import com.babala.backend.service.*;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.access.prepost.PreAuthorize;
@RestController @RequestMapping("/api/admin") @RequiredArgsConstructor @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")
public class AdminAnalyticsController {
 private final AdminAnalyticsService analytics;
 private final OrderService orders;
 @GetMapping("/dashboard") public Overview overview(){return analytics.overview();}
 @GetMapping("/accounts") public PageResponse<Account> accounts(@RequestParam(defaultValue="") String query,@RequestParam(defaultValue="") String type,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size){return analytics.accounts(query,type,page,size);}
 @GetMapping("/customers") public PageResponse<AdminAnalyticsDto.Customer> customers(@RequestParam(defaultValue="") String query,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size){return analytics.customers(query,page,size);}
 @GetMapping("/customers/{id}") public AdminAnalyticsDto.Customer customer(@PathVariable Long id){return analytics.customer(id);}
 @GetMapping("/customers/{id}/merchants") public PageResponse<Partner> customerMerchants(@PathVariable Long id,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size){return analytics.customerMerchants(id,page,size);}
 @GetMapping("/customers/{id}/addresses") public PageResponse<AddressResponse> addresses(@PathVariable Long id,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size){return analytics.addresses(id,page,size);}
 @GetMapping("/merchants") public PageResponse<AdminAnalyticsDto.Merchant> merchants(@RequestParam(defaultValue="") String query,@RequestParam(required=false) Boolean delivery,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size){return analytics.merchants(query,delivery,page,size);}
 @GetMapping("/merchants/{id}") public AdminAnalyticsDto.Merchant merchant(@PathVariable Long id){return analytics.merchant(id);}
 @GetMapping("/merchants/{id}/customers") public PageResponse<Partner> merchantCustomers(@PathVariable Long id,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size){return analytics.merchantCustomers(id,page,size);}
 @GetMapping("/orders") public PageResponse<AdminAnalyticsDto.Order> orders(@RequestParam(required=false) Long merchantId,@RequestParam(required=false) Long customerId,@RequestParam(required=false) com.babala.backend.entity.OrderStatus status,@RequestParam(defaultValue="") String query,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size){return analytics.orders(merchantId,customerId,status,query,page,size);}
 @GetMapping("/orders/{id}") public OrderResponse order(@PathVariable Long id){return orders.adminGet(id);}
 @GetMapping("/merchants/{id}/delivery-partners") public PageResponse<Partner> merchantDelivery(@PathVariable Long id,@RequestParam(defaultValue="outgoing") String direction,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size){return analytics.deliveryPartners(id,null,direction,page,size);}
 @GetMapping("/customers/{id}/delivery-partners") public PageResponse<Partner> customerDelivery(@PathVariable Long id,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size){return analytics.deliveryPartners(null,id,"outgoing",page,size);}
 @GetMapping("/merchants/{id}/products") public PageResponse<ProductResponse> products(@PathVariable Long id,@RequestParam(defaultValue="") String query,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size){return analytics.products(id,query,page,size);}
 @GetMapping("/complaints") public PageResponse<ComplaintResponse> complaints(@RequestParam(required=false) Long merchantId,@RequestParam(required=false) Long customerId,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size){return analytics.complaints(merchantId,customerId,page,size);}
}
