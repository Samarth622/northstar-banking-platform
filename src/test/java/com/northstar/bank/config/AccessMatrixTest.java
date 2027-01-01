package com.northstar.bank.config;

import static com.northstar.bank.identity.api.Authorities.CUSTOMER_PROFILE_READ_SELF;
import static com.northstar.bank.identity.api.Authorities.PLATFORM_HEALTH_READ_DETAILS;
import static com.northstar.bank.identity.api.Authorities.PRODUCT_CATALOGUE_READ_ALL;
import static com.northstar.bank.identity.api.Authorities.ROLE_CUSTOMER;
import static com.northstar.bank.identity.api.Authorities.ROLE_OPERATIONS_MAKER;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.anonymous;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;

import java.util.function.Supplier;

import static org.springframework.security.core.authority.AuthorityUtils.createAuthorityList;

import org.assertj.core.api.Assertions;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpMethod;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public class AccessMatrixTest {

    @Autowired
    private MockMvcTester mvc;

    enum Caller {
        ANONYMOUS(() -> anonymous()),
        CUSTOMER(() -> user("matrix.customer")
                .authorities(createAuthorityList(ROLE_CUSTOMER, CUSTOMER_PROFILE_READ_SELF))),
        STAFF(() -> user("matrix.operations")
                .authorities(createAuthorityList(ROLE_OPERATIONS_MAKER, PRODUCT_CATALOGUE_READ_ALL,
                        PLATFORM_HEALTH_READ_DETAILS)));

        private final Supplier<RequestPostProcessor> identity;

        Caller(Supplier<RequestPostProcessor> identity) {
            this.identity = identity;
        }

        RequestPostProcessor identity() {
            return identity.get();
        }
    }

    @ParameterizedTest(name = "{0} {1} {2} → {3}")
    @CsvSource(delimiter = '|', textBlock = """
                ANONYMOUS | GET    | /api/v1/products                    | 200
                CUSTOMER  | GET    | /api/v1/products                    | 200
                STAFF     | GET    | /api/v1/products                    | 200
                ANONYMOUS | GET    | /api/v1/products/NRB_SAVINGS_BASIC   | 200
                ANONYMOUS | GET    | /api/v1/products/NRB_SAVINGS_CLASSIC | 404
                ANONYMOUS | POST   | /api/v1/products                    | 401
                CUSTOMER  | POST   | /api/v1/products                    | 403
                STAFF     | DELETE | /api/v1/products/NRB_SAVINGS_BASIC   | 403
                ANONYMOUS | GET    | /api/v1/auth/csrf                   | 200
                ANONYMOUS | GET    | /api/v1/auth/session                | 401
                CUSTOMER  | GET    | /api/v1/auth/session                | 200
                STAFF     | GET    | /api/v1/auth/session                | 200
                ANONYMOUS | GET    | /api/v1/operations/products         | 401
                CUSTOMER  | GET    | /api/v1/operations/products         | 403
                STAFF     | GET    | /api/v1/operations/products         | 200
                ANONYMOUS | GET    | /actuator/health                    | 200
                ANONYMOUS | GET    | /actuator/health/readiness          | 200
                ANONYMOUS | GET    | /actuator                           | 401
                STAFF     | GET    | /actuator                           | 403
                ANONYMOUS | GET    | /actuator/env                       | 401
                ANONYMOUS | GET    | /api/v1/does-not-exist              | 401
                CUSTOMER  | GET    | /api/v1/does-not-exist              | 403
                STAFF     | GET    | /api/v1/does-not-exist              | 403
                ANONYMOUS | GET    | /error                              | 401
            """)
    void access_matrix(Caller caller, HttpMethod method, String path, int expectedStatus) {
        Assertions.assertThat(mvc.method(method).uri(path)
                .with(caller.identity())
                .with(csrf()))
                .hasStatus(expectedStatus);
    }

}
