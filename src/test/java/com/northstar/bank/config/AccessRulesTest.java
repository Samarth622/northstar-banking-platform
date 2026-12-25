package com.northstar.bank.config;

import static com.northstar.bank.identity.api.Authorities.ROLE_CUSTOMER;
import static com.northstar.bank.identity.api.Authorities.CUSTOMER_PROFILE_READ_SELF;

import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

import com.northstar.bank.identity.api.Authorities;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AccessRulesTest {

    @Autowired
    private MockMvcTester mvc;

    @Nested
    class AnonymousCaller {

        @Test
        void readsThePublicCatalogue() {
            Assertions.assertThat(mvc.get().uri("/api/v1/products")).hasStatusOk();
        }

        @Test
        void seeHealthStatusButNoDetails() {
            Assertions.assertThat(mvc.get().uri("/actuator/health"))
                    .hasStatusOk()
                    .bodyJson().doesNotHavePath("$.components");
        }

        @Test
        void mustAuthenticateToReadSession() {
            Assertions.assertThat(mvc.get().uri("/api/v1/auth/session"))
                    .hasStatus(HttpStatus.UNAUTHORIZED)
                    .hasContentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON)
                    .bodyJson().extractingPath("$.code").isEqualTo("AUTHENTICATION_REQUIRED");
        }

        @Test
        void mustAuthenticateForTheStaffCatalogue() {
            Assertions.assertThat(mvc.get().uri("/api/v1/operations/products"))
                    .hasStatus(HttpStatus.UNAUTHORIZED);
        }

        @Test
        void cannotDiscoverWhichPathsExist() {
            Assertions.assertThat(mvc.get().uri("/api/v1/does-not-exist"))
                    .hasStatus(HttpStatus.UNAUTHORIZED);
        }
    }

    @Nested
    @WithMockUser(username = "test.customer", authorities = { ROLE_CUSTOMER, CUSTOMER_PROFILE_READ_SELF })
    class Customer {

        @Test
        void readsItsOwnSession() {
            Assertions.assertThat(mvc.get().uri("/api/v1/auth/session"))
                    .hasStatusOk()
                    .bodyJson().extractingPath("$.username").isEqualTo("test.customer");
        }

        @Test
        void isDeniedTheStaffCatalogue() {
            Assertions.assertThat(mvc.get().uri("/api/v1/operations/products"))
                    .hasStatus(HttpStatus.FORBIDDEN)
                    .hasContentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON)
                    .bodyJson().extractingPath("$.code").isEqualTo("ACCESS_DENIED");
        }

        @Test
        void seesHealthStatusButNoDetails() {
            Assertions.assertThat(mvc.get().uri("/actuator/health"))
                    .hasStatusOk()
                    .bodyJson().doesNotHavePath("$.components");
        }

        @Test
        void isDeniedUnknownPaths() {
            Assertions.assertThat(mvc.get().uri("/api/v1/does-not-exist"))
                    .hasStatus(HttpStatus.FORBIDDEN);
        }
    }

    @Nested
    @WithMockUser(username = "test.operations", authorities = { Authorities.ROLE_OPERATIONS_MAKER,
            Authorities.PRODUCT_CATALOGUE_READ_ALL, Authorities.PLATFORM_HEALTH_READ_DETAILS })
    class OperationsStaff {

        @Test
        void readsTheFullCatalogueIncludingWithdrawnProducts() {
            Assertions.assertThat(mvc.get().uri("/api/v1/operations/products"))
                    .hasStatusOk()
                    .bodyJson().extractingPath("$.items[*].productCode").asArray()
                    .contains("NRB_SAVINGS_BASIC", "NRB_SAVINGS_CLASSIC");
        }

        @Test
        void seesHealthDetails() {
            Assertions.assertThat(mvc.get().uri("/actuator/health"))
                    .hasStatusOk()
                    .bodyJson().hasPath("$.components.db");
        }
    }

    @Nested
    class CapabilitiesNotRoles {

        @Test
        @WithMockUser(authorities = Authorities.ROLE_OPERATIONS_MAKER)
        void theStaffRoleAloneIsNotEnough() {
            Assertions.assertThat(mvc.get().uri("/api/v1/operations/products"))
                    .hasStatus(HttpStatus.FORBIDDEN);
        }

        @Test
        @WithMockUser(authorities = Authorities.PRODUCT_CATALOGUE_READ_ALL)
        void theCapabilityIsWhatCounts() {
            Assertions.assertThat(mvc.get().uri("/api/v1/operations/products"))
                    .hasStatusOk();
        }
    }
}
