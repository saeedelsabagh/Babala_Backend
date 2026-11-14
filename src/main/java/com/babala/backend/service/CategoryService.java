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
import org.springframework.cache.annotation.*;
@Service @RequiredArgsConstructor @Transactional
public class CategoryService {
    private final CategoryRepository categories;
    private final CurrentUserService current;
    private final MerchantService merchants;
    @Cacheable(cacheNames="categories",key="#merchantId+':'+#owner+':'+#query+':'+#page+':'+#size") @Transactional(readOnly=true)
    public PageResponse<CategoryResponse> list(Long merchantId,boolean owner,String query,int page,int size) {
        merchants.active(merchantId);
        var result=owner?categories.findByMerchantIdAndNameStartingWith(merchantId,Paging.query(query),Paging.of(page,size))
            :categories.findByMerchantIdAndActiveTrueAndNameStartingWith(merchantId,Paging.query(query),Paging.of(page,size));
        return PageResponse.from(result.map(this::response));
    }
    @CacheEvict(cacheNames="categories",allEntries=true)
    public CategoryResponse create(CategoryRequest request) {
        var category=new Category();category.setMerchant(current.merchant());apply(category,request);return response(categories.save(category));
    }
    @CacheEvict(cacheNames="categories",allEntries=true)
    public CategoryResponse update(Long id,CategoryRequest request) {
        var category=owned(id,current.merchant().getId());apply(category,request);return response(category);
    }
    public Category owned(Long id,Long merchantId) {
        return categories.findByIdAndMerchantId(id,merchantId).orElseThrow(() -> new ResourceNotFoundException("Category not found"));
    }
    private void apply(Category category,CategoryRequest request) { category.setName(request.name().trim());category.setDescription(request.description());category.setActive(request.active()); }
    private CategoryResponse response(Category category) { return new CategoryResponse(category.getId(),category.getName(),category.getDescription(),category.getActive()); }
}
