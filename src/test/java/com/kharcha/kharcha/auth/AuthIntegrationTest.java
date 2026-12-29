package com.kharcha.kharcha.auth;

import com.jayway.jsonpath.JsonPath;
import com.kharcha.kharcha.IntegrationTestBase;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AuthIntegrationTest extends IntegrationTestBase {

    @Test
    void registerReturnsTheUserWithoutAnySecrets() throws Exception {
        mvc.perform(postJson("/api/v1/auth/register", credentials("a@example.com", "secret123")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("a@example.com"))
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.passwordHash").doesNotExist())
                .andExpect(jsonPath("$.password").doesNotExist());
    }

    @Test
    void duplicateEmailIsRejectedEvenWithDifferentCase() throws Exception {
        register("Dup@Example.com", "secret123");
        mvc.perform(postJson("/api/v1/auth/register", credentials("dup@example.com", "secret123")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void invalidInputGetsAJsonErrorNotAStackTrace() throws Exception {
        mvc.perform(postJson("/api/v1/auth/register", credentials("not-an-email", "short")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").isNotEmpty())
                .andExpect(jsonPath("$.path").value("/api/v1/auth/register"));
    }

    @Test
    void wrongPasswordAndUnknownEmailLookIdentical() throws Exception {
        register("a@example.com", "secret123");

        mvc.perform(postJson("/api/v1/auth/login", credentials("a@example.com", "wrong-password")))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Invalid email or password"));
        mvc.perform(postJson("/api/v1/auth/login", credentials("nobody@example.com", "secret123")))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Invalid email or password"));
    }

    @Test
    void protectedEndpointsNeedAValidToken() throws Exception {
        Session s = signUpAndLogin("a@example.com");

        mvc.perform(get("/api/v1/users/me")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/users/me").header("Authorization", "Bearer not-a-token"))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/users/me").header("Authorization", "Bearer " + s.access() + "x"))
                .andExpect(status().isUnauthorized());   // tampered signature

        mvc.perform(withAuth(get("/api/v1/users/me"), s))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("a@example.com"));
    }

    @Test
    void refreshRotatesTheTokenAndReuseRevokesTheWholeFamily() throws Exception {
        Session first = signUpAndLogin("a@example.com");

        Session second = refresh(first.refresh());
        assertThat(second.refresh()).isNotEqualTo(first.refresh());
        mvc.perform(withAuth(get("/api/v1/users/me"), second)).andExpect(status().isOk());

        // Presenting the already-used token looks like theft...
        mvc.perform(postJson("/api/v1/auth/refresh", refreshBody(first.refresh())))
                .andExpect(status().isUnauthorized());
        // ...so even the newest token from that login is now dead.
        mvc.perform(postJson("/api/v1/auth/refresh", refreshBody(second.refresh())))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void logoutRevokesTheRefreshToken() throws Exception {
        Session s = signUpAndLogin("a@example.com");

        mvc.perform(postJson("/api/v1/auth/logout", refreshBody(s.refresh())))
                .andExpect(status().isNoContent());
        mvc.perform(postJson("/api/v1/auth/refresh", refreshBody(s.refresh())))
                .andExpect(status().isUnauthorized());
        // logging out twice, or with junk, is harmless
        mvc.perform(postJson("/api/v1/auth/logout", refreshBody("junk")))
                .andExpect(status().isNoContent());
    }

    private Session refresh(String refreshToken) throws Exception {
        String body = mvc.perform(postJson("/api/v1/auth/refresh", refreshBody(refreshToken)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        return new Session(JsonPath.read(body, "$.accessToken"), JsonPath.read(body, "$.refreshToken"));
    }

    private static String refreshBody(String token) {
        return "{\"refreshToken\":\"%s\"}".formatted(token);
    }
}
