package com.northstar.bank.shared.error;

import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.Test;
import org.mockito.BDDMockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import com.northstar.bank.identity.api.Authorities;
import com.northstar.bank.product.application.ProductCatalogService;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public class UnexpectedErrorTest {
    
    @Autowired
    private MockMvcTester mvc;
    
    @MockitoBean
    private ProductCatalogService productCatalogService;
    
    @Test
    void anUnexpectedFailureRevealsNothingButAnErrorId() throws Exception {
        BDDMockito.given(productCatalogService.listActiveProducts())
                .willThrow(new IllegalStateException("connection to db-internal.northstar:5433 refused"));

        MvcTestResult result = mvc.get().uri("/api/v1/products").exchange();

        Assertions.assertThat(result)
                .hasStatus(HttpStatus.INTERNAL_SERVER_ERROR)
                .hasContentType(MediaType.APPLICATION_PROBLEM_JSON)
                .bodyJson().extractingPath("$.code").isEqualTo("INTERNAL_ERROR");
        Assertions.assertThat(result).bodyJson().hasPath("$.errorId");
        Assertions.assertThat(result.getResponse().getContentAsString())
                .doesNotContain("db-internal", "5433", "IllegalStateException");
    }
    
    @Test
    void aSecurityExceptionFromInsideMvcStillGivesAnonymousCallers401() {
        BDDMockito.given(productCatalogService.listActiveProducts()).willThrow(new AccessDeniedException("test"));

        Assertions.assertThat(mvc.get().uri("/api/v1/products"))
                .hasStatus(HttpStatus.UNAUTHORIZED)
                .bodyJson().extractingPath("$.code").isEqualTo("AUTHENTICATION_REQUIRED");
    }
    
    @Test
    @WithMockUser(authorities = Authorities.ROLE_CUSTOMER)
    void aSecurityExceptionFromInsideMvcGivesAuthenticatedCallers403() {
        BDDMockito.given(productCatalogService.listActiveProducts()).willThrow(new AccessDeniedException("test"));

        Assertions.assertThat(mvc.get().uri("/api/v1/products"))
                .hasStatus(HttpStatus.FORBIDDEN)
                .bodyJson().extractingPath("$.code").isEqualTo("ACCESS_DENIED");
    }

}
