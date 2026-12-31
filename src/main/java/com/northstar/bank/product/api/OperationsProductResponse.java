package com.northstar.bank.product.api;

import com.northstar.bank.product.application.ProductCatalogueEntry;
import com.northstar.bank.shared.money.Money;

public record OperationsProductResponse(
    String productCode,
    String name,
    String currency,
    String minOpeningAmount,
    boolean active
) {
    
    public static OperationsProductResponse from(ProductCatalogueEntry entry){
        Money minOpening = entry.minOpeningAmount();
        return new OperationsProductResponse(
            entry.productCode(), 
            entry.name(),
            minOpening.currency().getCurrencyCode(),
            minOpening.toPlaString(),
            entry.active()
        );
    }

}
