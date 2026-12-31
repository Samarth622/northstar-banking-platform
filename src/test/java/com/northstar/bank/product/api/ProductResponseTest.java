package com.northstar.bank.product.api;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import com.northstar.bank.product.application.ProductSummary;
import com.northstar.bank.shared.money.Money;

public class ProductResponseTest {
    
    @Test
    void money_is_split_into_a_currency_code_and_a_two_decimal_amount() {
        ProductSummary summary = new ProductSummary("NRB_TEST", "Test Savings", Money.of("1000", "INR"));
        
        ProductResponse response = ProductResponse.from(summary);
        
        assertThat(response.currency()).isEqualTo("INR");
        assertThat(response.minOpeningAmount()).isEqualTo("1000.00");
    }

}
