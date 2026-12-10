package com.northstar.bank.product.application;

import java.math.BigDecimal;

public record ProductSummary(
    String productCode,
    String name,
    String currency,
    BigDecimal minOpeningAmount
) {
}
