package com.northstar.bank.product.api;

import com.northstar.bank.product.application.ProductSummary;
import com.northstar.bank.shared.money.Money;

public record ProductResponse(
    String productCode,
    String name,
    String currency,
    String minOpeningAmount
) {
    
    static ProductResponse from(ProductSummary summary) {
        Money minOpening = summary.minOpeningAmount();
        return new ProductResponse(
            summary.productCode(),
            summary.name(),
            minOpening.currency().getCurrencyCode(),
            minOpening.toPlaString()
        );
    }

}
