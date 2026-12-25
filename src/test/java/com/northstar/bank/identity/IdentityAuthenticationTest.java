package com.northstar.bank.identity;

import java.util.List;

import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

import com.jayway.jsonpath.JsonPath;

import jakarta.servlet.http.HttpSession;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
public class IdentityAuthenticationTest {
    
    private static final String CSRF_URL = "/api/v1/auth/csrf";
    private static final String LOGIN_URL = "/api/v1/auth/login";
    private static final String LOGOUT_URL = "/api/v1/auth/logout";
    private static final String SESSION_URL = "/api/v1/auth/session";
    private static final String CSRF_HEADER = "X-CSRF-TOKEN";
    
    private static final String SYNTHETIC_TEST_PASSWORD = "Synthetic-Test-Only-Pass-1";

    @Autowired
    private MockMvcTester mvc;

    @Autowired
    private JdbcClient jdbcClient;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Value("${northstar.identity.seed.customer-password}")
    private String customerPassword;

    @Value("${northstar.identity.seed.staff-password}")
    private String staffPassword;
    
    @Nested
    class Login {
        
        @Test
        void succeedsWithTheRightPasswordAndReturnsTheSessionSummary() throws Exception {
            Assertions.assertThat(login(new MockHttpSession(), "asha.customer", customerPassword))
                .hasStatusOk()
                .bodyJson().extractingPath("$.authorities").asArray()
                .contains("ROLE_CUSTOMER", "customer:profile:read:self");
        }
        
        @Test
        void neverReturnsThePasswordOrItsHash() throws Exception {
            MockHttpSession session = new MockHttpSession();
            String loginBody = login(session, "asha.customer", customerPassword).getResponse().getContentAsString();
            String sessionBody = mvc.get().uri(SESSION_URL).session(session).exchange().getResponse().getContentAsString();

            Assertions.assertThat(loginBody).doesNotContain(customerPassword, "{bcrypt}");
            Assertions.assertThat(sessionBody).doesNotContain(customerPassword, "{bcrypt}");
        }
        
        @Test
        void changesTheSessionId() throws Exception {
            MockHttpSession session = new MockHttpSession();
            fetchCsrfToken(session);
            String idBeforeLogin = session.getId();
            
            MvcTestResult result = login(session, "asha.customer", customerPassword);

            Assertions.assertThat(result).hasStatusOk();
            HttpSession sessionAfterLogin = result.getRequest().getSession(false);
            Assertions.assertThat(sessionAfterLogin).isNotNull();
            Assertions.assertThat(sessionAfterLogin.getId()).isNotEqualTo(idBeforeLogin);
        }
        
        @Test
        void wrongPasswordAndUnknownUserGetIdenticalResponses() throws Exception {
            MvcTestResult wrongPassword = login(new MockHttpSession(), "asha.customer", "wrong-" + customerPassword);
            MvcTestResult unknownUser = login(new MockHttpSession(), "nobody.here", SYNTHETIC_TEST_PASSWORD);

            Assertions.assertThat(wrongPassword)
                    .hasStatus(HttpStatus.UNAUTHORIZED)
                    .bodyJson().extractingPath("$.code").isEqualTo("LOGIN_FAILED");
            Assertions.assertThat(wrongPassword.getResponse().getContentAsString())
                    .isEqualTo(unknownUser.getResponse().getContentAsString());
        }
        
        @Test
        void isRejectedWithoutACsrfToken() {
            Assertions.assertThat(mvc.post().uri(LOGIN_URL)
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .param("username", "asha.customer")
                    .param("password", customerPassword))
                    .hasStatus(HttpStatus.FORBIDDEN)
                    .bodyJson().extractingPath("$.code").isEqualTo("CSRF_TOKEN_INVALID");
        }
    }
    
    @Nested
    class SessionLifecycle {
        
        @Test
        void theSessionAuthenticatesLaterRequestsWithoutThePassword() throws Exception {
            MockHttpSession session = new MockHttpSession();
            Assertions.assertThat(login(session, "ravi.operations", staffPassword)).hasStatusOk();

            Assertions.assertThat(mvc.get().uri(SESSION_URL).session(session))
                    .hasStatusOk()
                    .bodyJson().extractingPath("$.username").isEqualTo("ravi.operations");
        }
        
        @Test
        void aCsrfTokenFromBeforeLoginIsRejectedAfterIt() throws Exception {
            MockHttpSession session = new MockHttpSession();
            String tokenBeforeLogin = fetchCsrfToken(session);
            Assertions.assertThat(login(session, tokenBeforeLogin, "asha.customer", customerPassword)).hasStatusOk();

            Assertions.assertThat(mvc.post().uri(LOGOUT_URL).session(session).header(CSRF_HEADER, tokenBeforeLogin))
                    .hasStatus(HttpStatus.FORBIDDEN)
                    .bodyJson().extractingPath("$.code").isEqualTo("CSRF_TOKEN_INVALID");
        }
        
        @Test
        void logoutInvalidatesTheSession() throws Exception {
            MockHttpSession session = new MockHttpSession();
            Assertions.assertThat(login(session, "asha.customer", customerPassword)).hasStatusOk();

            Assertions.assertThat(mvc.post().uri(LOGOUT_URL).session(session).header(CSRF_HEADER, fetchCsrfToken(session)))
                    .hasStatus(HttpStatus.NO_CONTENT);
            Assertions.assertThat(session.isInvalid()).isTrue();
        }
    }
    
    @Nested
    class IdentityStatus {
        
        @Test
        void anEnabledUnlockedIdentityCanLogIn() throws Exception {   // positive control
            createCustomerIdentity("test.enabled", true, false);
            Assertions.assertThat(login(new MockHttpSession(), "test.enabled", SYNTHETIC_TEST_PASSWORD)).hasStatusOk();
        }

        @Test
        void aDisabledIdentityCannotLogInEvenWithTheRightPassword() throws Exception {
            createCustomerIdentity("test.disabled", false, false);
            Assertions.assertThat(login(new MockHttpSession(), "test.disabled", SYNTHETIC_TEST_PASSWORD))
                    .hasStatus(HttpStatus.UNAUTHORIZED)
                    .bodyJson().extractingPath("$.code").isEqualTo("LOGIN_FAILED");
        }
        
        @Test
        void aLockedIdentityCannotLogInEvenWithTheRightPassword() throws Exception {
            createCustomerIdentity("test.locked", true, true);
            Assertions.assertThat(login(new MockHttpSession(), "test.locked", SYNTHETIC_TEST_PASSWORD))
                    .hasStatus(HttpStatus.UNAUTHORIZED)
                    .bodyJson().extractingPath("$.code").isEqualTo("LOGIN_FAILED");
        }
    }
    
    @Nested
    class PasswordStorage {
        
        @Test
        void storedPasswordsAreBcryptHashesNeverRawValues() {
            List<String> hashes = jdbcClient.sql("SELECT password_hash FROM identity_users")
                    .query(String.class).list();

            Assertions.assertThat(hashes)
                    .isNotEmpty()
                    .allSatisfy(hash -> Assertions.assertThat(hash).startsWith("{bcrypt}"))
                    .doesNotContain(customerPassword, staffPassword);
        }

        @Test
        void theDatabaseRefusesAPlainTextPassword() {
            Assertions.assertThatThrownBy(() -> jdbcClient
                    .sql("INSERT INTO identity_users (username, password_hash) VALUES ('test.plain', '{noop}synthetic')")
                    .update())
                    .isInstanceOf(DataIntegrityViolationException.class)
                    .hasMessageContaining("ck_identity_users_password_hash_not_plain");
        }
    }
    
    private String fetchCsrfToken(MockHttpSession session) throws Exception {
        MvcTestResult result = mvc.get().uri(CSRF_URL).session(session).exchange();
        Assertions.assertThat(result).hasStatusOk();
        return JsonPath.read(result.getResponse().getContentAsString(), "$.token");
    }
    
    private MvcTestResult login(MockHttpSession session, String username, String password) throws Exception {
        return login(session, fetchCsrfToken(session), username, password);
    }
    
    private MvcTestResult login(MockHttpSession session, String csrfToken, String username, String password) {
        return mvc.post().uri(LOGIN_URL)
                .session(session)
                .with(sessionCookieOf(session))
                .header(CSRF_HEADER, csrfToken)
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .param("username", username)
                .param("password", password)
                .exchange();
    }
    
    private void createCustomerIdentity(String username, boolean enabled, boolean locked) {
        Long id = jdbcClient.sql("""
                        INSERT INTO identity_users (username, password_hash, enabled, locked)
                        VALUES (:username, :hash, :enabled, :locked)
                        RETURNING id""")
                .param("username", username)
                .param("hash", passwordEncoder.encode(SYNTHETIC_TEST_PASSWORD))
                .param("enabled", enabled)
                .param("locked", locked)
                .query(Long.class).single();
        jdbcClient.sql("INSERT INTO identity_user_roles (user_id, role_code) VALUES (:id, 'CUSTOMER')")
                .param("id", id)
                .update();
    }
    
    private static RequestPostProcessor sessionCookieOf(MockHttpSession session) {
        return request -> {
            request.setRequestedSessionId(session.getId());
            request.setRequestedSessionIdValid(true);
            request.setRequestedSessionIdFromCookie(true);
            return request;
        };
    }

}
