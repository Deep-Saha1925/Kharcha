package com.kharcha.kharcha;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.TimeZone;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Boots the whole application (real security chain, real Flyway migrations, real PostgreSQL) and
 * drives it over MockMvc. The AI key is blanked so tests never call an external API, even if
 * ANTHROPIC_API_KEY is set on your machine: categorization uses the keyword rules.
 */
@SpringBootTest(properties = "kharcha.ai.api-key=")
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
public abstract class IntegrationTestBase {

    static {
        // Same as KharchaApplication.main(): keep the JVM in UTC so results don't depend on the machine.
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"));
    }

    public record Session(String access, String refresh) {}

    @Autowired
    protected MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    /** Each test starts from an empty database (default categories are kept). */
    @BeforeEach
    void cleanDatabase() {
        jdbc.update("delete from expenses");
        jdbc.update("delete from budgets");
        jdbc.update("delete from refresh_tokens");
        jdbc.update("delete from categories where user_id is not null");
        jdbc.update("delete from users");
    }

    // ---------- request helpers ----------

    protected static MockHttpServletRequestBuilder postJson(String path, String json) {
        return post(path).contentType(MediaType.APPLICATION_JSON).content(json);
    }

    protected static MockHttpServletRequestBuilder putJson(String path, String json) {
        return put(path).contentType(MediaType.APPLICATION_JSON).content(json);
    }

    protected static MockHttpServletRequestBuilder withAuth(MockHttpServletRequestBuilder request, Session s) {
        return request.header("Authorization", "Bearer " + s.access());
    }

    protected static String credentials(String email, String password) {
        return "{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, password);
    }

    // ---------- scenario helpers ----------

    protected void register(String email, String password) throws Exception {
        mvc.perform(postJson("/api/v1/auth/register", credentials(email, password)))
                .andExpect(status().isCreated());
    }

    protected Session login(String email, String password) throws Exception {
        String body = mvc.perform(postJson("/api/v1/auth/login", credentials(email, password)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        return new Session(JsonPath.read(body, "$.accessToken"), JsonPath.read(body, "$.refreshToken"));
    }

    protected Session signUpAndLogin(String email) throws Exception {
        register(email, "secret123");
        return login(email, "secret123");
    }

    protected long categoryId(Session s, String name) throws Exception {
        String body = mvc.perform(withAuth(get("/api/v1/categories"), s))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        List<Integer> ids = JsonPath.read(body, "$[?(@.name=='" + name + "')].id");
        return ids.get(0).longValue();
    }

    protected long createExpense(Session s, String json) throws Exception {
        String body = mvc.perform(withAuth(postJson("/api/v1/expenses", json), s))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        Number id = JsonPath.read(body, "$.id");
        return id.longValue();
    }

    /** Minimal expense JSON. categoryId may be null. */
    protected static String expenseJson(long amountMinor, Long categoryId, String merchant, String spentAt) {
        return """
                {"amountMinor":%d,"categoryId":%s,"merchant":%s,"spentAt":"%s"}"""
                .formatted(amountMinor, categoryId, merchant == null ? "null" : "\"" + merchant + "\"", spentAt);
    }
}
