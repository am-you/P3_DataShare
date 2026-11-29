package fr.datashare.auth;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

// Am.Yo : JWT HS256
class JwtServiceTest {

    private JwtService jwtService;

    @BeforeEach
    void setUp() {
        jwtService = new JwtService("01234567890123456789012345678901", 3600);
    }

    @Test
    void generateAndValidateToken() {
        String token = jwtService.generateToken("user@example.com");

        assertThat(jwtService.extractEmail(token)).isEqualTo("user@example.com");
        assertThat(jwtService.isTokenValid(token, "user@example.com")).isTrue();
        assertThat(jwtService.isTokenValid(token, "other@example.com")).isFalse();
        assertThat(jwtService.getExpirationSeconds()).isEqualTo(3600);
    }

    @Test
    void rejectsTamperedToken() {
        String token = jwtService.generateToken("user@example.com") + "x";

        assertThatThrownBy(() -> jwtService.extractEmail(token)).isInstanceOf(RuntimeException.class);
    }
}
