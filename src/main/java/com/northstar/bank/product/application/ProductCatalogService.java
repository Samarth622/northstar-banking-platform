package com.northstar.bank.product.application;

import com.northstar.bank.identity.api.Authorities;
import com.northstar.bank.product.infrastructure.AccountProductEntity;
import com.northstar.bank.product.infrastructure.AccountProductRepository;
import com.northstar.bank.shared.money.Money;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Currency;
import java.util.List;
import java.util.Optional;

@Service 
@Transactional(readOnly = true)
public class ProductCatalogService {
    
    private final AccountProductRepository repository;

    public ProductCatalogService(AccountProductRepository repository) {
        this.repository = repository;
    }
    
    @PreAuthorize("permitAll()")
    public List<ProductSummary> listActiveProducts() {
        return repository.findByActiveTrueOrderByProductCodeAsc()
               .stream()
               .map(ProductCatalogService::toSummary)
               .toList();
    }
    
    @PreAuthorize("permitAll()")
    public Optional<ProductSummary> findActiveProduct(String productCode) {
        return repository.findByProductCodeAndActiveTrue(productCode)
               .map(ProductCatalogService::toSummary);
    }
    
    @PreAuthorize("hasAuthority('" + Authorities.PRODUCT_CATALOGUE_READ_ALL + "')")
    public List<ProductCatalogueEntry> listAllProducts() {
        return repository.findAllByOrderByProductCodeAsc().stream()
                .map(ProductCatalogService::toCatalogueEntry)
                .toList();
    }
    
    private static ProductSummary toSummary(AccountProductEntity entity) {
        return new ProductSummary(
            entity.getProductCode(),
            entity.getName(),
            minOpeningAmount(entity)
        );
    }
    
    private static ProductCatalogueEntry toCatalogueEntry(AccountProductEntity entity){
        return new ProductCatalogueEntry(
            entity.getProductCode(),
            entity.getName(),
            minOpeningAmount(entity),
            entity.isActive()
        );
    }
    
    private static Money minOpeningAmount(AccountProductEntity entity) {
        return new Money(entity.getMinOpeningAmount(), Currency.getInstance(entity.getCurrency()));
    }

}
