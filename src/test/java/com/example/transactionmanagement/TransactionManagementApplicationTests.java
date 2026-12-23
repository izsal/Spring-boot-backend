package com.example.transactionmanagement;

import com.example.transactionmanagement.dto.LoginResponse;
import com.example.transactionmanagement.dto.TransactionResponse;
import com.example.transactionmanagement.dto.UserResponse;
import com.example.transactionmanagement.security.RequestLoggingFilter;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import tools.jackson.databind.ObjectMapper;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(locations = "classpath:application-test-${test.database:h2}.properties")
class TransactionManagementApplicationTests {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired JdbcTemplate jdbc;
    @Autowired PasswordEncoder encoder;

    private String credentials(String username) {
        return """
                {"username":"%s","password":"Belajar123"}
                """.formatted(username);
    }

    private ResultActions send(MockHttpServletRequestBuilder request, String body) throws Exception {
        return mvc.perform(request.contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private <T> T read(ResultActions result, Class<T> type) throws Exception {
        return json.readValue(result.andReturn().getResponse().getContentAsString(), type);
    }

    private UserResponse register(String name) throws Exception {
        var result = send(post("/api/auth/register"), credentials(name))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.passwordHash").doesNotExist())
                .andExpect(jsonPath("$.admin").value(false));
        return read(result, UserResponse.class);
    }

    private String login(String name) throws Exception {
        var result = send(post("/api/auth/login"), credentials(name))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.expiresAt").isNotEmpty());
        return "Bearer " + read(result, LoginResponse.class).accessToken();
    }

    @Test
    void swaggerUsesBearerAuthExceptForLoginAndRegistration() throws Exception {
        mvc.perform(get("/openapi.json"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.type").value("http"))
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.scheme").value("bearer"))
                .andExpect(jsonPath("$.security[0].bearerAuth").isArray())
                .andExpect(jsonPath("$.paths['/api/auth/login'].post.security").isArray())
                .andExpect(jsonPath("$.paths['/api/auth/login'].post.security").isEmpty())
                .andExpect(jsonPath("$.paths['/api/auth/register'].post.security").isArray())
                .andExpect(jsonPath("$.paths['/api/auth/register'].post.security").isEmpty())
                .andExpect(jsonPath("$.paths['/api/auth/me'].get.security").doesNotExist())
                .andExpect(jsonPath("$.paths['/api/auth/logout'].post.parameters").doesNotExist());
    }

    @Test
    @ExtendWith(OutputCaptureExtension.class)
    void requestLogShowsStatusAndDurationWithoutCredentials(CapturedOutput output) throws Exception {
        register("logtest");
        String token = login("logtest");
        mvc.perform(get("/api/auth/me?key=private-query").header("Authorization", token))
                .andExpect(status().isOk());
        mvc.perform(get("/api/transactions").header("Authorization", "Bearer private-token"))
                .andExpect(status().isUnauthorized());

        assertThat(output.getAll())
                .containsPattern("INFO.*POST /api/auth/register 201 \\d+ms")
                .containsPattern("INFO.*GET /api/auth/me 200 \\d+ms")
                .containsPattern("WARN.*GET /api/transactions 401 \\d+ms")
                .containsOnlyOnce("GET /api/transactions")
                .doesNotContain("Belajar123", "private-query", "private-token", token.substring(7));
    }

    @Test
    @ExtendWith(OutputCaptureExtension.class)
    void requestLogReportsServerErrorAndPropagatesException(CapturedOutput output) {
        var failure = new IllegalStateException("test failure");
        var request = new MockHttpServletRequest("GET", "/api/failure");
        var response = new MockHttpServletResponse();

        assertThatThrownBy(() -> new RequestLoggingFilter().doFilter(request, response, (req, res) -> {
            throw failure;
        })).isSameAs(failure);
        assertThat(output.getAll()).containsPattern("ERROR.*GET /api/failure 500 \\d+ms");
    }

    @Test
    void registrationValidatesInputAndStoresOnlyPasswordHash() throws Exception {
        send(post("/api/auth/register"), """
                {"username":"","password":"short"}
                """).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.username").exists())
                .andExpect(jsonPath("$.errors.password").exists());
        send(post("/api/auth/register"), """
                {"username":"admin","password":"Belajar123","admin":true}
                """).andExpect(status().isBadRequest());

        var user = register("ayu");
        String hash = jdbc.queryForObject("select password from users where id = ?", String.class, user.id());
        assertThat(encoder.matches("Belajar123", hash)).isTrue();
        send(post("/api/auth/register"), credentials("ayu")).andExpect(status().isConflict());
    }

    @Test
    void legacyPasswordsCannotBeUsedAsPlaintextCredentials() throws Exception {
        jdbc.update("""
                insert into users (id, username, password, created_at, admin, version)
                values (?, ?, ?, current_timestamp, false, 0)
                """, UUID.randomUUID(), "legacy", "Belajar123");
        send(post("/api/auth/login"), credentials("legacy")).andExpect(status().isUnauthorized());
    }

    @Test
    void middlewareRejectsInvalidExpiredReplacedAndRevokedTokens() throws Exception {
        var user = register("bima");
        mvc.perform(get("/api/transactions")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/users").header("Authorization", "Bearer invalid"))
                .andExpect(status().isUnauthorized());
        send(post("/api/auth/login"), credentials("bima").replace("Belajar123", "PasswordSalah"))
                .andExpect(status().isUnauthorized());

        String first = login("bima");
        String second = login("bima");
        mvc.perform(get("/api/auth/me").header("Authorization", first)).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/auth/me").header("Authorization", second))
                .andExpect(status().isOk()).andExpect(jsonPath("$.id").value(user.id().toString()));
        mvc.perform(post("/api/auth/logout").header("Authorization", second)).andExpect(status().isNoContent());
        mvc.perform(get("/api/auth/me").header("Authorization", second)).andExpect(status().isUnauthorized());

        String third = login("bima");
        jdbc.update("update users set token_expires_at = current_timestamp where id = ?", user.id());
        mvc.perform(get("/api/auth/me").header("Authorization", third)).andExpect(status().isUnauthorized());
    }

    @Test
    void userCanEditOwnProfileAndPasswordChangeRevokesToken() throws Exception {
        var user = register("citra");
        String token = login("citra");
        String path = "/api/users/" + user.id();
        send(put(path).header("Authorization", token), """
                {"username":"citra2"}
                """).andExpect(status().isOk()).andExpect(jsonPath("$.username").value("citra2"));
        String next = login("citra2");
        send(put(path).header("Authorization", next), credentials("citra2").replace("Belajar123", "PasswordBaru"))
                .andExpect(status().isOk());
        mvc.perform(get(path).header("Authorization", next)).andExpect(status().isUnauthorized());
        send(post("/api/auth/login"), credentials("citra2")).andExpect(status().isUnauthorized());
        send(post("/api/auth/login"), credentials("citra2").replace("Belajar123", "PasswordBaru"))
                .andExpect(status().isOk());
    }

    @Test
    void onlyAdminCanListAndCreateUsersAndManageOtherAccounts() throws Exception {
        var admin = register("dimas");
        String token = login("dimas");
        mvc.perform(get("/api/users").header("Authorization", token)).andExpect(status().isForbidden());
        send(post("/api/users").header("Authorization", token), credentials("eka"))
                .andExpect(status().isForbidden());

        jdbc.update("update users set admin = true where id = ?", admin.id());
        var result = send(post("/api/users").header("Authorization", token), credentials("eka"))
                .andExpect(status().isCreated());
        var user = read(result, UserResponse.class);
        String path = "/api/users/" + user.id();
        mvc.perform(get("/api/users?size=1").header("Authorization", token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content.length()").value(1));
        mvc.perform(get(path).header("Authorization", token)).andExpect(status().isOk());
        send(put(path).header("Authorization", token), credentials("dimas")).andExpect(status().isConflict());
        mvc.perform(delete(path).header("Authorization", token)).andExpect(status().isNoContent());
        mvc.perform(get(path).header("Authorization", token)).andExpect(status().isNotFound());
        send(post("/api/transactions").header("Authorization", token), """
                {"reference":"MISSING","amount":1,"userId":"%s"}
                """.formatted(UUID.randomUUID())).andExpect(status().isNotFound());
    }

    @Test
    void adminCanFilterTransactionsAndReadLegacyRowsWithoutAnOwner() throws Exception {
        var admin = register("joko");
        var owner = register("kiki");
        jdbc.update("update users set admin = true where id = ?", admin.id());
        jdbc.update("""
                insert into transactions (id, reference, amount, status, created_at, updated_at)
                values (?, ?, ?, ?, current_timestamp, current_timestamp)
                """, UUID.randomUUID(), "LEGACY", 25, "PAID");
        String token = login("joko");
        String ownerToken = login("kiki");
        mvc.perform(get("/api/transactions/LEGACY").header("Authorization", token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("PAID"));
        mvc.perform(get("/api/transactions/LEGACY").header("Authorization", ownerToken))
                .andExpect(status().isNotFound());
        send(post("/api/transactions").header("Authorization", token), """
                {"reference":"ASSIGNED","amount":1.25,"userId":"%s"}
                """.formatted(owner.id())).andExpect(status().isCreated());
        mvc.perform(get("/api/transactions?userId={id}", owner.id()).header("Authorization", token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].reference").value("ASSIGNED"));
        mvc.perform(get("/api/transactions/ASSIGNED").header("Authorization", ownerToken))
                .andExpect(status().isOk());
    }

    @Test
    void transactionCrudPreservesDecimalAmountAndProtectsLinkedUser() throws Exception {
        var user = register("fitri");
        String token = login("fitri");
        String body = """
                {"reference":"INV-001","amount":12500.25}
                """;
        var created = send(post("/api/transactions").header("Authorization", token), body)
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/transactions/INV-001"))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.userId").value(user.id().toString()));
        var tx = read(created, TransactionResponse.class);
        send(post("/api/transactions").header("Authorization", token), body).andExpect(status().isConflict());
        mvc.perform(delete("/api/users/{id}", user.id()).header("Authorization", token))
                .andExpect(status().isConflict());
        mvc.perform(get("/api/transactions/INV-001").header("Authorization", token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.amount").value(12500.25));
        send(put("/api/transactions/{id}", tx.id()).header("Authorization", token), """
                {"amount":15000,"status":"SUCCESS"}
                """).andExpect(status().isOk()).andExpect(jsonPath("$.reference").value("INV-001"))
                .andExpect(jsonPath("$.updatedAt").exists());
        mvc.perform(get("/api/transactions?status=SUCCESS&size=1").header("Authorization", token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].amount").value(15000));
        mvc.perform(get("/api/transactions?status=PENDING").header("Authorization", token))
                .andExpect(jsonPath("$.totalElements").value(0));
        mvc.perform(delete("/api/transactions/{id}", tx.id()).header("Authorization", token))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/transactions/INV-001").header("Authorization", token))
                .andExpect(status().isNotFound());
    }

    @Test
    void differentUsersCannotReadOrModifyEachOthersData() throws Exception {
        var owner = register("gita");
        register("hani");
        String ownerToken = login("gita");
        String other = login("hani");
        var created = send(post("/api/transactions").header("Authorization", ownerToken), """
                {"reference":"PRIVATE","amount":100}
                """).andExpect(status().isCreated());
        var tx = read(created, TransactionResponse.class);
        mvc.perform(get("/api/users/{id}", owner.id()).header("Authorization", other))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/transactions").header("Authorization", other))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(0));
        mvc.perform(get("/api/transactions/PRIVATE").header("Authorization", other))
                .andExpect(status().isNotFound());
        mvc.perform(delete("/api/transactions/{id}", tx.id()).header("Authorization", other))
                .andExpect(status().isNotFound());
        send(put("/api/transactions/{id}", tx.id()).header("Authorization", other), """
                {"amount":1,"status":"FAILED"}
                """).andExpect(status().isNotFound());
        send(post("/api/transactions").header("Authorization", other), """
                {"reference":"FOREIGN","amount":1,"userId":"%s"}
                """.formatted(owner.id())).andExpect(status().isForbidden());
        mvc.perform(get("/api/transactions?userId={id}", owner.id()).header("Authorization", other))
                .andExpect(status().isForbidden());
    }

    @Test
    void invalidTransactionInputAndPaginationReturnBadRequest() throws Exception {
        register("indah");
        String token = login("indah");
        for (String amount : new String[]{"0", "-1", "12.345", "null"}) {
            send(post("/api/transactions").header("Authorization", token), """
                    {"reference":"TEST","amount":%s}
                    """.formatted(amount)).andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errors.amount").exists());
        }
        send(post("/api/transactions").header("Authorization", token), """
                {"reference":"BAD","amount":10,"status":"INVALID"}
                """).andExpect(status().isBadRequest());
        for (String query : new String[]{"size=101", "page=-1", "status=UNKNOWN", "userId=invalid"}) {
            mvc.perform(get("/api/transactions?" + query).header("Authorization", token))
                    .andExpect(status().isBadRequest());
        }
    }
}
