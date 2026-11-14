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
public class ShipmentService {
    private final ShipmentRepository shipments;
    private final CurrentUserService current;
    @Transactional(readOnly=true)
    public PageResponse<ShipmentResponse> list(int page,int size) {
        return PageResponse.from(shipments.findByOrderMerchantId(current.merchant().getId(),Paging.of(page,size)).map(this::response));
    }
    public ShipmentResponse update(Long id,UpdateShipmentRequest request) {
        var shipment=shipments.findByIdAndOrderMerchantId(id,current.merchant().getId()).orElseThrow(() -> new ResourceNotFoundException("Shipment not found"));
        shipment.setTrackingNumber(request.trackingNumber());shipment.setEstimatedDeliveryAt(request.estimatedDeliveryAt());shipment.setNotes(request.notes());return response(shipment);
    }
    private ShipmentResponse response(Shipment shipment) {
        var order=shipment.getOrder();return new ShipmentResponse(shipment.getId(),order.getId(),order.getOrderNumber(),order.getCustomer().getFullName(),shipment.getTrackingNumber(),shipment.getDeliveryStatus(),shipment.getShippedAt(),shipment.getDeliveredAt());
    }

}
