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
    @Transactional(readOnly=true)
    public PageResponse<CustomerResponse> list(String query,int page,int size) {
        return PageResponse.from(links.search(current.merchant().getId(),Paging.prefix(query),Paging.of(page,size)).map(this::response));
    }
    @Transactional(readOnly=true)
    public CustomerProfileResponse profile(Long id) {
        Long merchantId=current.merchant().getId();var link=owned(id,merchantId);
        var defaultAddresses=addresses.findByCustomerIdAndDefaultAddressTrue(id).stream().map(AddressService::response).toList();
        return new CustomerProfileResponse(response(link),defaultAddresses,orders.countByMerchantIdAndCustomerId(merchantId,id),orders.customerSales(merchantId,id),complaints.countByMerchantIdAndCustomerIdAndStatus(merchantId,id,ComplaintStatus.OPEN));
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
        return new CustomerResponse(customer.getId(),customer.getFullName(),user.getPhone(),user.getEmail(),user.getBackupPhone(),link.getBlocked(),link.getNotes());
    }

}
