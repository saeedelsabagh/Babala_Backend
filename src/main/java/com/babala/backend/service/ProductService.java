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
public class ProductService {
    private final ProductRepository products;
    private final MerchantStockRepository stocks;
    private final InventoryMovementRepository movements;
    private final CurrentUserService current;
    private final MerchantService merchants;
    private final MerchantSettingService settings;
    private final CategoryService categories;
    @Transactional(readOnly=true)
    public PageResponse<ProductResponse> list(Long merchantId,String query,int page,int size) {
        merchants.active(merchantId);
        boolean owner=current.principal().isMerchant()&&merchantId.equals(current.principal().merchantId());
        return visibleList(merchantId,query,page,size,owner);
    }
    @Transactional(readOnly=true)
    public PageResponse<ProductResponse> publicList(Long merchantId,String query,int page,int size) {
        merchants.active(merchantId);
        return visibleList(merchantId,query,page,size,false);
    }
    private PageResponse<ProductResponse> visibleList(Long merchantId,String query,int page,int size,boolean owner) {
        var visibility=settings.get(merchantId);
        var result=products.search(merchantId,Paging.prefix(query),Paging.of(page,size));
        var quantities=new HashMap<Long,MerchantStock>();
        var ids=result.getContent().stream().map(Product::getId).toList();
        if(!ids.isEmpty())stocks.findByMerchantIdAndProductIdIn(merchantId,ids).forEach(stock -> quantities.put(stock.getProduct().getId(),stock));
        return PageResponse.from(result.map(product -> response(product,quantities.get(product.getId()),owner,visibility)));
    }
    public ProductResponse create(com.babala.backend.dto.product.CreateProductRequest request) {
        Merchant merchant=current.merchant();var product=new Product();product.setMerchant(merchant);product.setName(request.name().trim());product.setSku(normalizeSku(request.sku()));
        product.setUnitName(request.unitName().trim());product.setPrice(request.price());product.setDescription(request.description());product.setLowStockThreshold(request.lowStockThreshold());
        if(request.categoryId()!=null)product.setCategory(categories.owned(request.categoryId(),merchant.getId()));
        products.save(product);
        var stock=new MerchantStock();stock.setMerchant(merchant);stock.setProduct(product);stock.setQuantity(request.initialQuantity()==null?BigDecimal.ZERO:request.initialQuantity());stocks.saveAndFlush(stock);
        if(stock.getQuantity().signum()!=0)movement(stock,stock.getQuantity(),MovementType.OPENING,"Opening stock");
        return response(product,stock,true,settings.get(merchant.getId()));
    }
    public ProductResponse update(Long id,UpdateProductRequest request) {
        Merchant merchant=current.merchant();var product=owned(id,merchant.getId());
        product.setName(request.name().trim());product.setSku(normalizeSku(request.sku()));product.setUnitName(request.unitName().trim());product.setPrice(request.price());
        product.setCategory(request.categoryId()==null?null:categories.owned(request.categoryId(),merchant.getId()));product.setDescription(request.description());product.setAvailable(request.available());product.setLowStockThreshold(request.lowStockThreshold());
        return response(product,stocks.findByProductIdAndMerchantId(id,merchant.getId()).orElseThrow(),true,settings.get(merchant.getId()));
    }
    @Transactional(readOnly=true)
    public PageResponse<ProductResponse> lowStock(int page,int size) {
        Long merchantId=current.merchant().getId();
        var visibility=settings.get(merchantId);
        return PageResponse.from(stocks.lowStock(merchantId,Paging.of(page,size)).map(stock -> response(stock.getProduct(),stock,true,visibility)));
    }
    public StockResponse updateStock(Long productId,UpdateStockRequest request) {
        Long merchantId=current.merchant().getId();
        var stock=stocks.lockStock(productId,merchantId).orElseThrow(() -> new ResourceNotFoundException("Stock not found"));
        if(!Objects.equals(stock.getVersion(),request.version()))throw new ConflictException("Stock changed; reload it before editing");
        BigDecimal change=request.quantity().subtract(stock.getQuantity());
        stock.setQuantity(request.quantity());
        if(change.signum()!=0)movement(stock,change,MovementType.ADJUSTMENT,request.notes());
        stocks.flush();return new StockResponse(productId,stock.getQuantity(),stock.getVersion());
    }
    @Transactional(readOnly=true)
    public PageResponse<MovementResponse> movements(Long productId,int page,int size) {
        Long merchantId=current.merchant().getId();owned(productId,merchantId);
        return PageResponse.from(movements.findByMerchantIdAndMerchantStockProductId(merchantId,productId,Paging.of(page,size)).map(m -> new MovementResponse(m.getId(),productId,m.getQuantityChange(),m.getMovementType(),m.getOrder()==null?null:m.getOrder().getId(),m.getOrderItem()==null?null:m.getOrderItem().getId(),m.getNotes(),m.getCreatedAt())));
    }
    public Product owned(Long id,Long merchantId) { return products.findByIdAndMerchantId(id,merchantId).orElseThrow(() -> new ResourceNotFoundException("Product not found")); }
    private String normalizeSku(String sku) { return sku==null||sku.isBlank()?null:sku.trim().toUpperCase(Locale.ROOT); }
    private void movement(MerchantStock stock,BigDecimal change,MovementType type,String notes) {
        var movement=new InventoryMovement();movement.setMerchantStock(stock);movement.setMerchant(stock.getMerchant());movement.setQuantityChange(change);movement.setMovementType(type);movement.setPerformedBy(current.user());movement.setNotes(notes);movements.save(movement);
    }
    private ProductResponse response(Product product,MerchantStock stock,boolean owner,SettingsResponse visibility) {
        return new ProductResponse(product.getId(),product.getCategory()==null?null:product.getCategory().getId(),product.getName(),product.getSku(),product.getDescription(),product.getUnitName(),owner||visibility.showProductPrices()?product.getPrice():null,
            owner||visibility.showProductQuantities()?stock==null?BigDecimal.ZERO:stock.getQuantity():null,product.getAvailable(),owner&&stock!=null?stock.getVersion():null,owner?product.getLowStockThreshold():null);
    }

}
