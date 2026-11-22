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
public class CustomerService {
    private final MerchantCustomerRepository links;
    private final CustomerRepository customers;
    private final CustomerAddressRepository addresses;
    private final OrderRepository orders;
    private final ComplaintRepository complaints;
    private final CurrentUserService current;
    private final MerchantCustomerDirectoryRepository directory;
    private final DeliveryRequestRepository deliveryRequests;
    private final MerchantRepository merchants;
    public record BusinessCustomerProfile(CustomerResponse customer,String address,long requestCount,long pendingCount,long acceptedCount,long completedCount) {}
    @Transactional(readOnly=true)
    public PageResponse<CustomerResponse> list(String query,int page,int size) {
        Long merchantId=current.merchant().getId();Paging.of(page,size);
        return PageResponse.from(directory.directory(merchantId,Paging.prefix(query),org.springframework.data.domain.PageRequest.of(page,size)).map(row->row.getKind().equals("CUSTOMER")?response(owned(row.getEntryId(),merchantId)):businessResponse(merchants.findById(row.getEntryId()).orElseThrow())));
    }
    @Transactional(readOnly=true)
    public CustomerProfileResponse profile(Long id) {
        Long merchantId=current.merchant().getId();var link=owned(id,merchantId);
        var defaultAddresses=addresses.findByCustomerIdAndDefaultAddressTrue(id).stream().map(AddressService::response).toList();
        return new CustomerProfileResponse(response(link),defaultAddresses,orders.countByMerchantIdAndCustomerId(merchantId,id),orders.customerSales(merchantId,id),complaints.countByMerchantIdAndCustomerIdAndStatusIn(merchantId,id,List.of(ComplaintStatus.OPEN,ComplaintStatus.IN_PROGRESS)));
    }
    public CustomerResponse updateNotes(Long id,CustomerNoteRequest request) {
        var link=owned(id,current.merchant().getId());link.setBlocked(request.blocked());link.setNotes(request.notes());return response(link);
    }
    public void updateMyProfile(UpdateCustomerRequest request) {
        var customer=current.customer();customer.setFullName(request.fullName().trim());customer.getUser().setBackupPhone(request.backupPhone());
    }
    public MerchantCustomer owned(Long customerId,Long merchantId) {
        return links.findByMerchantIdAndCustomerId(merchantId,customerId).orElseThrow(() -> new ResourceNotFoundException("Customer not found for this merchant"));
    }
    private CustomerResponse response(MerchantCustomer link) {
        Customer customer=link.getCustomer();User user=customer.getUser();
        return new CustomerResponse(customer.getId(),customer.getFullName(),customer.getPhone(),user==null?null:user.getEmail(),user==null?null:user.getBackupPhone(),link.getBlocked(),link.getNotes(),"CUSTOMER",null);
    }
    public BusinessCustomerProfile businessProfile(Long senderId){var office=current.merchant();if(!deliveryRequests.existsByDeliveryMerchantIdAndOrderMerchantId(office.getId(),senderId))throw new ResourceNotFoundException("Business customer not found");var sender=merchants.findById(senderId).orElseThrow(()->new ResourceNotFoundException("Business customer not found"));String address=java.util.stream.Stream.of(sender.getGovernorate(),sender.getCity(),sender.getStreet(),sender.getFloorNumber(),sender.getApartmentNumber()).filter(Objects::nonNull).collect(java.util.stream.Collectors.joining("، "));return new BusinessCustomerProfile(businessResponse(sender),address,deliveryRequests.countByDeliveryMerchantIdAndOrderMerchantId(office.getId(),senderId),deliveryRequests.countByDeliveryMerchantIdAndOrderMerchantIdAndStatus(office.getId(),senderId,DeliveryRequestStatus.PENDING),deliveryRequests.countByDeliveryMerchantIdAndOrderMerchantIdAndStatus(office.getId(),senderId,DeliveryRequestStatus.ACCEPTED),deliveryRequests.countByDeliveryMerchantIdAndOrderMerchantIdAndStatus(office.getId(),senderId,DeliveryRequestStatus.COMPLETED));}
    private CustomerResponse businessResponse(Merchant sender){var user=sender.getUser();return new CustomerResponse(sender.getId(),sender.getBusinessName(),sender.getPhone(),user.getEmail(),user.getBackupPhone(),false,null,"MERCHANT",sender.getMerchantCode());}

}
