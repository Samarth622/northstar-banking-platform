package com.northstar.bank.product.application;

import com.northstar.bank.shared.money.Money;

public record ProductCatalogueEntry(
    String productCode,
    String name,
    Money minOpeningAmount,
    boolean active
) {

}
