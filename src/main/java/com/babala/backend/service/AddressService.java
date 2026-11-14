package com.babala.backend.service;
import com.babala.backend.entity.*;
import com.babala.backend.repository.*;
import com.babala.backend.dto.api.*;
import com.babala.backend.exception.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.access.AccessDeniedException;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;

@Service @RequiredArgsConstructor @Transactional
public class AddressService {
    private final CustomerAddressRepository addresses;
    private final CustomerRepository customers;
    private final CurrentUserService current;
    public AddressResponse create(AddressRequest request) {
        Customer customer=customers.lockById(current.customer().getId()).orElseThrow();
        return response(createFor(customer,request,addresses.findByCustomerIdAndDefaultAddressTrue(customer.getId()).isEmpty()));
    }
    public CustomerAddress createFor(Customer customer,AddressRequest request,boolean defaultAddress) {
        var address=new CustomerAddress();address.setCustomer(customer);address.setAddressName(request.addressName().trim());
        address.setGovernorate(request.governorate().trim());address.setCity(request.city().trim());address.setStreet(request.street().trim());
        address.setFloorNumber(request.floorNumber());address.setApartmentNumber(request.apartmentNumber());
        address.setAdditionalDetails(request.additionalDetails());address.setDefaultAddress(defaultAddress);
        return addresses.save(address);
    }
    @Transactional(readOnly=true)
    public PageResponse<AddressResponse> list(int page,int size) {
        return PageResponse.from(addresses.findByCustomerId(current.customer().getId(),Paging.of(page,size)).map(AddressService::response));
    }
    @Transactional(readOnly=true)
    public AddressResponse defaultAddress() {
        return addresses.findByCustomerIdAndDefaultAddressTrue(current.customer().getId()).stream()
            .findFirst().map(AddressService::response).orElse(null);
    }
    public void makeDefault(Long id) {
        Long customerId=current.customer().getId();customers.lockById(customerId).orElseThrow();
        var address=addresses.findByIdAndCustomerId(id,customerId).orElseThrow(() -> new ResourceNotFoundException("Address not found"));
        addresses.findByCustomerIdAndDefaultAddressTrue(customerId).forEach(old -> old.setDefaultAddress(false));
        addresses.flush();address.setDefaultAddress(true);
    }
    public void delete(Long id) {
        var address=addresses.findByIdAndCustomerId(id,current.customer().getId()).orElseThrow(() -> new ResourceNotFoundException("Address not found"));
        // Historical orders keep a snapshot, but their original FK is retained.
        addresses.delete(address);addresses.flush();
    }
    public static AddressResponse response(CustomerAddress a) {
        return new AddressResponse(a.getId(),a.getAddressName(),a.getGovernorate(),a.getCity(),a.getStreet(),a.getFloorNumber(),a.getApartmentNumber(),a.getAdditionalDetails(),Boolean.TRUE.equals(a.getDefaultAddress()));
    }

}
