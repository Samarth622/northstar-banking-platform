package com.northstar.bank.product.application;

import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;

import com.northstar.bank.identity.api.Authorities;

@SpringBootTest
@ActiveProfiles("test")
public class ProductCatalogMethodSecurityTest {

    @Autowired
    private ProductCatalogService productCatalogService;

    @Test
    void anonymousCallerIsRejected() {
        Assertions.assertThatThrownBy(() -> productCatalogService.listAllProducts())
                .isInstanceOf(AuthenticationException.class);
    }

    @Test
    @WithMockUser(authorities = {Authorities.ROLE_CUSTOMER, Authorities.CUSTOMER_PROFILE_READ_SELF})
    void customerIsDenied() {
        Assertions.assertThatThrownBy(() -> productCatalogService.listAllProducts())
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    @WithMockUser(authorities = Authorities.PRODUCT_CATALOGUE_READ_ALL)
    void staffWithTheCapabilityGetsEveryProduct() {
        Assertions.assertThat(productCatalogService.listAllProducts())
                .extracting(ProductCatalogueEntry::productCode)
                .contains("NRB_SAVINGS_BASIC", "NRB_SAVINGS_CLASSIC");
    }

    @Test
    void publicUseCaseNeedsNoIdentity() {
        Assertions.assertThat(productCatalogService.listActiveProducts())
                .extracting(ProductSummary::productCode)
                .containsExactly("NRB_SAVINGS_BASIC");
    }
}
