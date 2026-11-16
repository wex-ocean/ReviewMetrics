package com.reviewmetrics.security;

import com.reviewmetrics.config.JwtConfig;
import com.reviewmetrics.domain.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtException;

import java.util.Base64;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtServiceTest {

    // 48 bytes base64 encoded
    private static final String TEST_SECRET = Base64.getEncoder().encodeToString(
            "123456789012345678901234567890123456789012345678".getBytes()
    );
    private static final String OTHER_SECRET = Base64.getEncoder().encodeToString(
            "abcdefghijklmnopqrstuvwxyzabcdefghijklmnopqrstuv".getBytes()
    );
    private static final String ISSUER = "reviewmetrics";

    private JwtConfig jwtConfig;
    private JwtDecoder jwtDecoder;
    private JwtService jwtService;
    private User testUser;

    @BeforeEach
    void setUp() {
        jwtConfig = new JwtConfig(TEST_SECRET, ISSUER);
        JwtEncoder jwtEncoder = jwtConfig.jwtEncoder();
        jwtDecoder = jwtConfig.jwtDecoder();
        jwtService = new JwtService(jwtEncoder, ISSUER, 60);

        testUser = new User();
        testUser.setId(UUID.randomUUID());
        testUser.setEmail("alice@example.com");
        testUser.setName("Alice");
    }

    @Test
    void generatedTokenDecodesAndReturnsRightSubAndEmailAndClaims() {
        String token = jwtService.generateToken(testUser);
        assertThat(token).isNotBlank();

        Jwt jwt = jwtDecoder.decode(token);
        assertThat(jwt.getSubject()).isEqualTo(testUser.getId().toString());
        assertThat(jwt.getClaimAsString("email")).isEqualTo("alice@example.com");
        assertThat(jwt.getClaimAsString("iss")).isEqualTo(ISSUER);
        assertThat(jwt.getIssuedAt()).isNotNull();
        assertThat(jwt.getExpiresAt()).isNotNull();

        // Claims must only contain sub, email, iss, iat, exp
        assertThat(jwt.getClaims().keySet()).containsExactlyInAnyOrder("sub", "email", "iss", "iat", "exp");
    }

    @Test
    void tamperedTokenIsRejected() {
        String token = jwtService.generateToken(testUser);
        String tamperedToken = token.substring(0, token.length() - 5) + "XXXXX";

        assertThatThrownBy(() -> jwtDecoder.decode(tamperedToken))
                .isInstanceOf(JwtException.class);
    }

    @Test
    void expiredTokenIsRejected() {
        JwtService expiredJwtService = new JwtService(jwtConfig.jwtEncoder(), ISSUER, -5);
        String expiredToken = expiredJwtService.generateToken(testUser);

        assertThatThrownBy(() -> jwtDecoder.decode(expiredToken))
                .isInstanceOf(JwtException.class);
    }

    @Test
    void tokenSignedWithAnotherSecretIsRejected() {
        JwtConfig otherConfig = new JwtConfig(OTHER_SECRET, ISSUER);
        JwtService otherService = new JwtService(otherConfig.jwtEncoder(), ISSUER, 60);

        String foreignToken = otherService.generateToken(testUser);

        assertThatThrownBy(() -> jwtDecoder.decode(foreignToken))
                .isInstanceOf(JwtException.class);
    }

    @Test
    void secretShorterThan32BytesFailsStartupOfJwtConfig() {
        String shortSecret = Base64.getEncoder().encodeToString("too-short-secret".getBytes()); // 16 bytes

        assertThatThrownBy(() -> new JwtConfig(shortSecret, ISSUER))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("at least 32 bytes");

        assertThatThrownBy(() -> new JwtConfig("", ISSUER))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("missing or empty");

        assertThatThrownBy(() -> new JwtConfig("not_base64!@#$%", ISSUER))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("not valid Base64");
    }
}
