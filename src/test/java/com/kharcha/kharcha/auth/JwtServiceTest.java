package com.kharcha.kharcha.auth;

import com.kharcha.kharcha.user.User;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Plain unit test: no Spring, no database, runs in milliseconds. */
class JwtServiceTest {

    private static final String SECRET = "unit-test-secret-that-is-at-least-32-bytes-long!!";
    private static final String OTHER_SECRET = "a-completely-different-secret-also-32-bytes-long!";

    private static User user(long id) {
        User u = new User("a@example.com", "hash");
        ReflectionTestUtils.setField(u, "id", id);
        return u;
    }

    @Test
    void roundTripsTheUserId() {
        JwtService jwt = new JwtService(SECRET, 900);
        assertThat(jwt.parseUserId(jwt.generateAccessToken(user(42)))).isEqualTo(42L);
    }

    @Test
    void rejectsATokenSignedWithAnotherKey() {
        String forged = new JwtService(OTHER_SECRET, 900).generateAccessToken(user(1));
        assertThatThrownBy(() -> new JwtService(SECRET, 900).parseUserId(forged))
                .isInstanceOf(JwtException.class);
    }

    @Test
    void rejectsAnExpiredToken() {
        String expired = new JwtService(SECRET, -10).generateAccessToken(user(1));
        assertThatThrownBy(() -> new JwtService(SECRET, 900).parseUserId(expired))
                .isInstanceOf(JwtException.class);
    }

    @Test
    void rejectsGarbage() {
        assertThatThrownBy(() -> new JwtService(SECRET, 900).parseUserId("definitely.not.jwt"))
                .isInstanceOf(JwtException.class);
    }
}
