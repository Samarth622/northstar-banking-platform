package com.northstar.bank.product.application;

import java.math.BigDecimal;

public record ProductCatalogueEntry(
    String productCode,
    String name,
    String currency,
    BigDecimal minOpeningAmount,
    boolean active
) {

}
