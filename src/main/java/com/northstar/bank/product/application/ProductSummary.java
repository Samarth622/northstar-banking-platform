package com.northstar.bank.product.application;

import com.northstar.bank.shared.money.Money;

public record ProductSummary(
    String productCode,
    String name,
    Money minOpeningAmount
) {
}
