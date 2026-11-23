package com.babala.backend.service;
import com.babala.backend.dto.api.*;
import com.babala.backend.repository.MerchantInboxRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.PageRequest;

@Service @RequiredArgsConstructor @Transactional(readOnly=true)
public class MerchantInboxService {
    private final MerchantInboxRepository inbox;
    private final OrderService orders;
    private final DeliveryRequestService delivery;
    private final CurrentUserService current;
    public record Entry(OrderSummaryResponse order,DeliveryRequestResponse delivery) {}
    public PageResponse<Entry> list(String query,int page,int size) {
        return list(query,page,size,false);
    }
    public PageResponse<Entry> list(String query,int page,int size,boolean unprinted) {
        Paging.of(page,size);
        var merchant=current.merchant();
        var rows=unprinted?inbox.unprinted(merchant.getId(),Boolean.TRUE.equals(merchant.getOffersDelivery()),Paging.prefix(query),PageRequest.of(page,size)):inbox.inbox(merchant.getId(),Boolean.TRUE.equals(merchant.getOffersDelivery()),Paging.prefix(query),PageRequest.of(page,size));
        return PageResponse.from(rows
            .map(row->row.getKind().equals("DELIVERY")?new Entry(null,delivery.incomingById(row.getEntryId())):new Entry(orders.get(row.getEntryId()).order(),null)));
    }
}
