package com.northstar.bank.product.api;

import static com.northstar.bank.identity.api.Authorities.PRODUCT_CATALOGUE_READ_ALL;
import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public class ProductApiContractTest {

    @Autowired
    private MockMvcTester mvc;

    @Test
    void public_catalogue_matches_the_v1_contract_exactly() {
        assertThat(mvc.get().uri("/api/v1/products"))
                .hasStatusOk()
                .bodyJson().isStrictlyEqualTo("""
                        {
                            "items": [
                                {
                                    "productCode": "NRB_SAVINGS_BASIC",
                                    "name": "Northstar Basic Savings",
                                    "currency": "INR",
                                    "minOpeningAmount": "1000.00"
                                }
                            ]
                        }""");
    }

    @Test
    void single_product_matches_the_v1_contract_exactly() {
        assertThat(mvc.get().uri("/api/v1/products/NRB_SAVINGS_BASIC"))
                .hasStatusOk()
                .bodyJson().isStrictlyEqualTo("""
                        {
                            "productCode": "NRB_SAVINGS_BASIC",
                            "name": "Northstar Basic Savings",
                            "currency": "INR",
                            "minOpeningAmount": "1000.00"
                        }""");
    }

    @Test
    @WithMockUser(authorities = PRODUCT_CATALOGUE_READ_ALL)
    void staff_catalogue_matches_its_v1_contract_exactly() {
        assertThat(mvc.get().uri("/api/v1/operations/products"))
                .hasStatusOk()
                .bodyJson().isStrictlyEqualTo("""
                        {
                          "items": [
                            {
                              "productCode": "NRB_SAVINGS_BASIC",
                              "name": "Northstar Basic Savings",
                              "currency": "INR",
                              "minOpeningAmount": "1000.00",
                              "active": true
                            },
                            {
                              "productCode": "NRB_SAVINGS_CLASSIC",
                              "name": "Northstar Classic Savings",
                              "currency": "INR",
                              "minOpeningAmount": "5000.00",
                              "active": false
                            }
                          ]
                        }""");
    }

}
