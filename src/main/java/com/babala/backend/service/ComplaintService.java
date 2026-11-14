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
public class ComplaintService {
    private final ComplaintRepository complaints;
    private final CurrentUserService current;
    private final CustomerService customers;
    private final MerchantService merchants;
    public ComplaintResponse create(ComplaintRequest request) {
        Merchant merchant=merchants.active(request.merchantId());Customer customer;
        if(current.principal().isMerchant()) {
            if(!merchant.getId().equals(current.merchant().getId()))throw new AccessDeniedException("Wrong merchant");
            if(request.customerId()==null)throw new BusinessRuleException("Customer ID is required");
            customer=customers.owned(request.customerId(),merchant.getId()).getCustomer();
        } else {
            customer=current.customer();
            if(request.customerId()!=null&&!request.customerId().equals(customer.getId()))throw new AccessDeniedException("Wrong customer");
            customers.owned(customer.getId(),merchant.getId());
        }
        var complaint=new Complaint();complaint.setMerchant(merchant);complaint.setCustomer(customer);complaint.setSubject(request.subject().trim());complaint.setMessage(request.message().trim());complaints.saveAndFlush(complaint);return response(complaint);
    }
    @Transactional(readOnly=true)
    public PageResponse<ComplaintResponse> list(int page,int size) {
        var result=current.principal().isMerchant()?complaints.findByMerchantId(current.merchant().getId(),Paging.of(page,size))
            :complaints.findByCustomerId(current.customer().getId(),Paging.of(page,size));
        return PageResponse.from(result.map(this::response));
    }
    @Transactional(readOnly=true)
    public PageResponse<ComplaintResponse> forCustomer(Long id,int page,int size) {
        Long merchantId=current.merchant().getId();customers.owned(id,merchantId);
        return PageResponse.from(complaints.findByMerchantIdAndCustomerId(merchantId,id,Paging.of(page,size)).map(this::response));
    }
    public ComplaintResponse status(Long id,ComplaintStatusRequest request) {
        var complaint=complaints.lockForMerchant(id,current.merchant().getId()).orElseThrow(() -> new ResourceNotFoundException("Complaint not found"));
        if(!Objects.equals(complaint.getVersion(),request.version()))throw new ConflictException("Complaint changed; reload it before editing");
        complaint.setStatus(request.status());complaints.flush();return response(complaint);
    }
    private ComplaintResponse response(Complaint complaint) {
        return new ComplaintResponse(complaint.getId(),complaint.getMerchant().getId(),complaint.getCustomer().getId(),complaint.getCustomer().getFullName(),complaint.getSubject(),complaint.getMessage(),complaint.getStatus(),complaint.getVersion(),complaint.getCreatedAt());
    }

}
