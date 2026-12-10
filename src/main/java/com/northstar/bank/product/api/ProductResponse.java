package com.northstar.bank.product.api;

import com.northstar.bank.product.application.ProductSummary;

import java.math.RoundingMode;

public record ProductResponse(
    String productCode,
    String name,
    String currency,
    String minOpeningAmount
) {
    
    static ProductResponse from(ProductSummary summary) {
        return new ProductResponse(
            summary.productCode(),
            summary.name(),
            summary.currency(),
            summary.minOpeningAmount()
                .setScale(2, RoundingMode.UNNECESSARY)
                .toPlainString()
        );
    }

}
