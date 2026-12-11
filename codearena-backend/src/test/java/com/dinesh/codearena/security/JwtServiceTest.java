package com.dinesh.codearena.security;

import com.dinesh.codearena.config.JwtProperties;
import com.dinesh.codearena.entity.Role;
import com.dinesh.codearena.entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class JwtServiceTest {

    private JwtService jwtService;
    private User user;

    @BeforeEach
    void setUp() {
        JwtProperties props = new JwtProperties(
                "unit-test-secret-key-at-least-32-bytes-long-123456",
                60_000L
        );
        jwtService = new JwtService(props);
        user = User.builder()
                .id(42L)
                .username("alice")
                .email("alice@example.com")
                .passwordHash("hashed")
                .role(Role.PARTICIPANT)
                .build();
    }

    @Test
    void generateAndValidateToken_succeedsForExpectedUser() {
        String token = jwtService.generateToken(user);

        assertThat(jwtService.extractUsername(token)).isEqualTo("alice");
        assertThat(jwtService.isTokenValid(token, "alice")).isTrue();
        assertThat(jwtService.isTokenValid(token, "bob")).isFalse();
    }

    @Test
    void isTokenValid_returnsFalseForTamperedToken() {
        String token = jwtService.generateToken(user);
        String tampered = token.substring(0, token.length() - 4) + "xxxx";

        assertThat(jwtService.isTokenValid(tampered, "alice")).isFalse();
    }
}

