package com.northstar.bank.product.api;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import com.northstar.bank.product.application.ProductCatalogueEntry;
import com.northstar.bank.shared.money.Money;

public class OperationsProductResponseTest {

    @Test
    void a_withdrawn_product_keeps_its_amount_format_and_active_flag() {
        ProductCatalogueEntry entry = new ProductCatalogueEntry(
            "NRB_TEST_OLD", "Old Test Savings", Money.of("5000.5", "INR"), false
        );
        
        OperationsProductResponse response = OperationsProductResponse.from(entry);
        
        assertThat(response.minOpeningAmount()).isEqualTo("5000.50");
        assertThat(response.active()).isFalse();
    }
}
