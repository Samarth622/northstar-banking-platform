package com.northstar.bank.product.api;

import java.math.RoundingMode;

import com.northstar.bank.product.application.ProductCatalogueEntry;

public record OperationsProductResponse(
    String productCode,
    String name,
    String currency,
    String minOpeningAmount,
    boolean active
) {
    
    public static OperationsProductResponse from(ProductCatalogueEntry entry){
        return new OperationsProductResponse(
            entry.productCode(), 
            entry.name(),
            entry.currency(),
            entry.minOpeningAmount().setScale(2, RoundingMode.UNNECESSARY).toPlainString(),
            entry.active()
        );
    }

}
