package com.reviewmetrics.web;

import com.reviewmetrics.config.JwtConfig;
import com.reviewmetrics.config.SecurityConfig;
import com.reviewmetrics.exception.ConflictException;
import com.reviewmetrics.exception.GlobalExceptionHandler;
import com.reviewmetrics.security.CustomAccessDeniedHandler;
import com.reviewmetrics.security.CustomAuthenticationEntryPoint;
import com.reviewmetrics.service.AuthService;
import com.reviewmetrics.web.dto.AuthResponse;
import com.reviewmetrics.web.dto.LoginRequest;
import com.reviewmetrics.web.dto.RegisterRequest;
import com.reviewmetrics.web.dto.UserResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AuthController.class)
@Import({
        SecurityConfig.class,
        JwtConfig.class,
        CustomAuthenticationEntryPoint.class,
        CustomAccessDeniedHandler.class,
        GlobalExceptionHandler.class
})
@TestPropertySource(properties = {
        "app.jwt.secret=MTIzNDU2Nzg5MDEyMzQ1Njc4OTAxMjM0NTY3ODkwMTIzNDU2Nzg=",
        "app.jwt.issuer=reviewmetrics"
})
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuthService authService;

    @Test
    void validRequestReturns201WithTokenAndUserAndNoPasswordOrHashFields() throws Exception {
        UUID userId = UUID.randomUUID();
        UserResponse userResponse = new UserResponse(userId, "Alice Smith", "alice@example.com");
        AuthResponse authResponse = new AuthResponse("mock-jwt-token-123", userResponse);

        when(authService.register(any(RegisterRequest.class))).thenReturn(authResponse);

        String jsonBody = """
                {
                    "name": "Alice Smith",
                    "email": "alice@example.com",
                    "password": "password123"
                }
                """;

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").value("mock-jwt-token-123"))
                .andExpect(jsonPath("$.user.id").value(userId.toString()))
                .andExpect(jsonPath("$.user.name").value("Alice Smith"))
                .andExpect(jsonPath("$.user.email").value("alice@example.com"))
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.passwordHash").doesNotExist())
                .andExpect(jsonPath("$.user.password").doesNotExist())
                .andExpect(jsonPath("$.user.passwordHash").doesNotExist());
    }

    @Test
    void invalidEmailReturns400WithFieldErrors() throws Exception {
        String jsonBody = """
                {
                    "name": "Alice Smith",
                    "email": "not-an-email",
                    "password": "password123"
                }
                """;

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.fieldErrors").isArray())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("email"));
    }

    @Test
    void shortPasswordReturns400WithFieldErrors() throws Exception {
        String jsonBody = """
                {
                    "name": "Alice Smith",
                    "email": "alice@example.com",
                    "password": "short"
                }
                """;

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.fieldErrors").isArray())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("password"));
    }

    @Test
    void blankNameReturns400WithFieldErrors() throws Exception {
        String jsonBody = """
                {
                    "name": "   ",
                    "email": "alice@example.com",
                    "password": "password123"
                }
                """;

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.fieldErrors").isArray())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("name"));
    }

    @Test
    void duplicateEmailReturns409Conflict() throws Exception {
        when(authService.register(any(RegisterRequest.class)))
                .thenThrow(new ConflictException("Email already in use"));

        String jsonBody = """
                {
                    "name": "Alice Smith",
                    "email": "alice@example.com",
                    "password": "password123"
                }
                """;

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonBody))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.error").value("Conflict"))
                .andExpect(jsonPath("$.message").value("Email already in use"))
                .andExpect(jsonPath("$.path").value("/api/auth/register"));
    }

    @Test
    void endpointWorksWithoutAuthorizationHeaderAndWithStaleToken() throws Exception {
        UUID userId = UUID.randomUUID();
        UserResponse userResponse = new UserResponse(userId, "Bob Jones", "bob@example.com");
        AuthResponse authResponse = new AuthResponse("mock-jwt-token-456", userResponse);

        when(authService.register(any(RegisterRequest.class))).thenReturn(authResponse);

        String jsonBody = """
                {
                    "name": "Bob Jones",
                    "email": "bob@example.com",
                    "password": "password123"
                }
                """;

        // Without Authorization header
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").value("mock-jwt-token-456"));

        // With stale or invalid Authorization header
        mockMvc.perform(post("/api/auth/register")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer stale-or-expired-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").value("mock-jwt-token-456"));
    }

    @Test
    void validLoginReturns200WithTokenAndUserAndNoPasswordOrHashFields() throws Exception {
        UUID userId = UUID.randomUUID();
        UserResponse userResponse = new UserResponse(userId, "Alice Smith", "alice@example.com");
        AuthResponse authResponse = new AuthResponse("mock-jwt-login-token", userResponse);

        when(authService.login(any(LoginRequest.class))).thenReturn(authResponse);

        String jsonBody = """
                {
                    "email": "alice@example.com",
                    "password": "correctPassword"
                }
                """;

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("mock-jwt-login-token"))
                .andExpect(jsonPath("$.user.id").value(userId.toString()))
                .andExpect(jsonPath("$.user.name").value("Alice Smith"))
                .andExpect(jsonPath("$.user.email").value("alice@example.com"))
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.passwordHash").doesNotExist())
                .andExpect(jsonPath("$.user.password").doesNotExist())
                .andExpect(jsonPath("$.user.passwordHash").doesNotExist());
    }

    @Test
    void serviceThrowingBadCredentialsExceptionReturns401WithGenericJsonShapeAndNoHint() throws Exception {
        when(authService.login(any(LoginRequest.class)))
                .thenThrow(new BadCredentialsException("Invalid email or password"));

        String jsonBody = """
                {
                    "email": "alice@example.com",
                    "password": "wrongPassword"
                }
                """;

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonBody))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.timestamp").isNotEmpty())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.error").value("Unauthorized"))
                .andExpect(jsonPath("$.message").value("Unauthorized"))
                .andExpect(jsonPath("$.path").value("/api/auth/login"))
                .andExpect(jsonPath("$.fieldErrors").doesNotExist());
    }

    @Test
    void blankEmailOnLoginReturns400WithFieldErrors() throws Exception {
        String jsonBody = """
                {
                    "email": "   ",
                    "password": "password123"
                }
                """;

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.fieldErrors").isArray())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("email"));
    }

    @Test
    void blankPasswordOnLoginReturns400WithFieldErrors() throws Exception {
        String jsonBody = """
                {
                    "email": "alice@example.com",
                    "password": "   "
                }
                """;

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.fieldErrors").isArray())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("password"));
    }

    @Test
    void loginEndpointWorksWithoutAuthorizationHeaderAndWithStaleToken() throws Exception {
        UUID userId = UUID.randomUUID();
        UserResponse userResponse = new UserResponse(userId, "Bob Jones", "bob@example.com");
        AuthResponse authResponse = new AuthResponse("mock-jwt-token-login", userResponse);

        when(authService.login(any(LoginRequest.class))).thenReturn(authResponse);

        String jsonBody = """
                {
                    "email": "bob@example.com",
                    "password": "password123"
                }
                """;

        // Without Authorization header
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("mock-jwt-token-login"));

        // With stale or invalid Authorization header
        mockMvc.perform(post("/api/auth/login")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer stale-or-expired-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("mock-jwt-token-login"));
    }
}
