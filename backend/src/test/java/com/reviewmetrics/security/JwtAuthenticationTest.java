package com.reviewmetrics.security;

import com.reviewmetrics.config.JwtConfig;
import com.reviewmetrics.config.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(JwtAuthenticationTest.TestMeController.class)
@Import({
        SecurityConfig.class,
        JwtConfig.class,
        CustomAuthenticationEntryPoint.class,
        CustomAccessDeniedHandler.class,
        JwtAuthenticationTest.TestMeController.class
})
@TestPropertySource(properties = {
        "app.jwt.secret=MTIzNDU2Nzg5MDEyMzQ1Njc4OTAxMjM0NTY3ODkwMTIzNDU2Nzg=",
        "app.jwt.issuer=reviewmetrics"
})
class JwtAuthenticationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtEncoder jwtEncoder;

    @Autowired
    private SecurityConfig securityConfig;

    @RestController
    static class TestMeController {
        @GetMapping("/api/test/me")
        public String me(Authentication authentication) {
            return authentication.getName();
        }
    }

    private String createToken(String sub, Instant issuedAt, Instant expiresAt) {
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("reviewmetrics")
                .issuedAt(issuedAt)
                .expiresAt(expiresAt)
                .subject(sub)
                .claim("email", "user@example.com")
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        return jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }

    @Test
    void noTokenOnProtectedEndpointReturns401Json() throws Exception {
        mockMvc.perform(get("/api/test/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.timestamp").isNotEmpty())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.error").value("Unauthorized"))
                .andExpect(jsonPath("$.message").value("Unauthorized"))
                .andExpect(jsonPath("$.path").value("/api/test/me"));
    }

    @Test
    void validTokenReturns200AndSubValue() throws Exception {
        String sub = "11111111-2222-3333-4444-555555555555";
        Instant now = Instant.now();
        String token = createToken(sub, now, now.plus(1, ChronoUnit.HOURS));

        mockMvc.perform(get("/api/test/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(content().string(sub));
    }

    @Test
    void tamperedTokenReturns401Json() throws Exception {
        String sub = "11111111-2222-3333-4444-555555555555";
        Instant now = Instant.now();
        String token = createToken(sub, now, now.plus(1, ChronoUnit.HOURS));
        String tamperedToken = token.substring(0, token.length() - 6) + "XXXXXX";

        mockMvc.perform(get("/api/test/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tamperedToken))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.timestamp").isNotEmpty())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.error").value("Unauthorized"))
                .andExpect(jsonPath("$.message").value("Unauthorized"))
                .andExpect(jsonPath("$.path").value("/api/test/me"));
    }

    @Test
    void expiredTokenReturns401Json() throws Exception {
        String sub = "11111111-2222-3333-4444-555555555555";
        Instant now = Instant.now();
        String expiredToken = createToken(sub, now.minus(2, ChronoUnit.HOURS), now.minus(1, ChronoUnit.HOURS));

        mockMvc.perform(get("/api/test/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + expiredToken))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.timestamp").isNotEmpty())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.error").value("Unauthorized"))
                .andExpect(jsonPath("$.message").value("Unauthorized"))
                .andExpect(jsonPath("$.path").value("/api/test/me"));
    }

    @Test
    void invalidTokenSentToAuthEndpointIsNotRejectedWith401() throws Exception {
        mockMvc.perform(get("/api/auth/anything")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer invalid-garbage-token"))
                .andExpect(status().isNotFound());
    }

    @Test
    void jwtGrantsRoleUserAuthorityAndUsesSubAsPrincipalName() {
        JwtAuthenticationConverter converter = securityConfig.jwtAuthenticationConverter();
        Jwt jwt = Jwt.withTokenValue("dummy-token")
                .header("alg", "HS256")
                .claim("sub", "user-uuid-12345")
                .claim("email", "test@example.com")
                .build();

        AbstractAuthenticationToken auth = converter.convert(jwt);
        assertThat(auth).isNotNull();
        assertThat(auth.getName()).isEqualTo("user-uuid-12345");
        assertThat(auth.getAuthorities()).extracting(GrantedAuthority::getAuthority)
                .contains("ROLE_USER");
    }

    @Test
    void queryParameterTokenIsIgnoredAndReturns401OnProtectedEndpoint() throws Exception {
        String sub = "11111111-2222-3333-4444-555555555555";
        Instant now = Instant.now();
        String token = createToken(sub, now, now.plus(1, ChronoUnit.HOURS));

        mockMvc.perform(get("/api/test/me").param("access_token", token))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }
}