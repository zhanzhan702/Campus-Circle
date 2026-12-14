package com.campus.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * JwtUtil 单元测试：生成 / 解析 / 校验 / 异常。
 */
class JwtUtilTest {

    private static final String SECRET = "campus-community-unit-test-secret-key-2026-0123456789";

    private JwtUtil jwtUtil;

    @BeforeEach
    void setUp() {
        jwtUtil = new JwtUtil(SECRET, 7);
    }

    @Test
    void shouldGenerateAndParseToken() {
        String token = jwtUtil.generateToken(42L, "20240101", "student");

        assertThat(token).isNotBlank();
        assertThat(token.split("\\.")).hasSize(3);
        assertThat(jwtUtil.getUserId(token)).isEqualTo(42L);
        assertThat(jwtUtil.getRole(token)).isEqualTo("student");
        assertThat(jwtUtil.isValid(token)).isTrue();
        assertThat(jwtUtil.parseToken(token).get("account", String.class)).isEqualTo("20240101");
    }

    @Test
    void shouldRejectInvalidToken() {
        assertThat(jwtUtil.isValid("not-a-jwt-token")).isFalse();
        assertThat(jwtUtil.isValid("a.b.c")).isFalse();
        assertThatThrownBy(() -> jwtUtil.getUserId("bad-token"))
                .isInstanceOf(RuntimeException.class);
    }

    @Test
    void shouldRejectTamperedToken() {
        String token = jwtUtil.generateToken(1L, "teacher", "teacher");
        String tampered = token.substring(0, token.length() - 3) + "abc";
        assertThat(jwtUtil.isValid(tampered)).isFalse();
    }

    @Test
    void shouldRejectTokenSignedByAnotherSecret() {
        JwtUtil another = new JwtUtil("another-secret-key-with-at-least-32-bytes-1234567890", 7);
        String token = another.generateToken(1L, "admin", "admin");
        assertThat(jwtUtil.isValid(token)).isFalse();
    }

    @Test
    void shouldRejectShortSecret() {
        assertThatThrownBy(() -> new JwtUtil("short", 7))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("32");
    }

    @Test
    void shouldExpireInSevenDays() {
        assertThat(jwtUtil.getExpireMillis()).isEqualTo(Duration.ofDays(7).toMillis());
    }
}
