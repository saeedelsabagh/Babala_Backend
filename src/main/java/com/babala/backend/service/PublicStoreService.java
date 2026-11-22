package com.babala.backend.service;
import com.babala.backend.repository.MerchantRepository;
import com.babala.backend.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.Locale;

@Service @RequiredArgsConstructor @Transactional(readOnly=true)
public class PublicStoreService {
    private final MerchantRepository merchants;
    public record Store(Long id,String code,String name,String description,boolean offersDelivery) {}
    public com.babala.backend.dto.api.PageResponse<Store> search(String query,int page,int size){return com.babala.backend.dto.api.PageResponse.from(merchants.publicSearch(Paging.prefix(query),Paging.of(page,size)).map(m->new Store(m.getId(),m.getMerchantCode(),m.getBusinessName(),m.getDescription(),Boolean.TRUE.equals(m.getOffersDelivery()))));}
    public Store get(String code) {
        var merchant=merchants.findByMerchantCodeAndActiveTrueAndDeletedAtIsNull(code.trim().toUpperCase(Locale.ROOT))
            .filter(m->Boolean.TRUE.equals(m.getUser().getActive())&&m.getUser().getDeletedAt()==null)
            .orElseThrow(()->new ResourceNotFoundException("Merchant not found"));
        return new Store(merchant.getId(),merchant.getMerchantCode(),merchant.getBusinessName(),merchant.getDescription(),Boolean.TRUE.equals(merchant.getOffersDelivery()));
    }
}
