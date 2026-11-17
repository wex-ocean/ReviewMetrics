package com.reviewmetrics.service;

import com.reviewmetrics.domain.User;
import com.reviewmetrics.exception.ConflictException;
import com.reviewmetrics.repository.UserRepository;
import com.reviewmetrics.security.JwtService;
import com.reviewmetrics.web.dto.AuthResponse;
import com.reviewmetrics.web.dto.LoginRequest;
import com.reviewmetrics.web.dto.RegisterRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private JwtService jwtService;

    private PasswordEncoder passwordEncoder;
    private AuthService authService;

    @BeforeEach
    void setUp() {
        passwordEncoder = Mockito.spy(new BCryptPasswordEncoder(4));
        authService = new AuthService(userRepository, passwordEncoder, jwtService);
    }

    @Test
    void registerStoresBCryptHashAndTrimsAndLowercasesEmail() {
        RegisterRequest request = new RegisterRequest(
                "   Alice Smith   ",
                "   Alice.Smith@Example.COM   ",
                "password123"
        );

        when(userRepository.existsByEmailIgnoreCase("alice.smith@example.com")).thenReturn(false);
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
            User user = invocation.getArgument(0);
            user.setId(UUID.randomUUID());
            return user;
        });
        when(jwtService.generateToken(any(User.class))).thenReturn("mock-jwt-token");

        AuthResponse response = authService.register(request);

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());
        User savedUser = userCaptor.getValue();

        assertThat(savedUser.getName()).isEqualTo("Alice Smith");
        assertThat(savedUser.getEmail()).isEqualTo("alice.smith@example.com");
        assertThat(savedUser.getPasswordHash()).isNotNull();
        assertThat(savedUser.getPasswordHash()).isNotEqualTo("password123");
        assertThat(passwordEncoder.matches("password123", savedUser.getPasswordHash())).isTrue();

        assertThat(response.token()).isEqualTo("mock-jwt-token");
        assertThat(response.user().name()).isEqualTo("Alice Smith");
        assertThat(response.user().email()).isEqualTo("alice.smith@example.com");
    }

    @Test
    void duplicateEmailThrowsConflictException() {
        RegisterRequest request = new RegisterRequest(
                "Bob",
                "duplicate@example.com",
                "password123"
        );

        when(userRepository.existsByEmailIgnoreCase("duplicate@example.com")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(request))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("already in use");

        verify(userRepository, never()).save(any());
        verify(jwtService, never()).generateToken(any());
    }

    @Test
    void savedUserPasswordHashIsNeverNull() {
        RegisterRequest request = new RegisterRequest(
                "Charlie",
                "charlie@example.com",
                "complexPassword#99"
        );

        when(userRepository.existsByEmailIgnoreCase("charlie@example.com")).thenReturn(false);
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
            User user = invocation.getArgument(0);
            user.setId(UUID.randomUUID());
            return user;
        });
        when(jwtService.generateToken(any(User.class))).thenReturn("token-charlie");

        authService.register(request);

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        assertThat(captor.getValue().getPasswordHash()).isNotNull().isNotBlank();
    }

    @Test
    void loginWithCorrectCredentialsReturnsTokenAndUser() {
        User user = new User();
        user.setId(UUID.randomUUID());
        user.setName("Alice");
        user.setEmail("alice@example.com");
        user.setPasswordHash(passwordEncoder.encode("correctPassword"));

        when(userRepository.findByEmailIgnoreCase("alice@example.com")).thenReturn(Optional.of(user));
        when(jwtService.generateToken(user)).thenReturn("jwt-token-login");

        LoginRequest request = new LoginRequest("alice@example.com", "correctPassword");
        AuthResponse response = authService.login(request);

        assertThat(response.token()).isEqualTo("jwt-token-login");
        assertThat(response.user().id()).isEqualTo(user.getId());
        assertThat(response.user().name()).isEqualTo("Alice");
        assertThat(response.user().email()).isEqualTo("alice@example.com");
    }

    @Test
    void loginWithWrongPasswordThrowsBadCredentialsException() {
        User user = new User();
        user.setId(UUID.randomUUID());
        user.setName("Alice");
        user.setEmail("alice@example.com");
        user.setPasswordHash(passwordEncoder.encode("correctPassword"));

        when(userRepository.findByEmailIgnoreCase("alice@example.com")).thenReturn(Optional.of(user));

        LoginRequest request = new LoginRequest("alice@example.com", "wrongPassword");

        assertThatThrownBy(() -> authService.login(request))
                .isInstanceOf(BadCredentialsException.class)
                .hasMessage("Invalid email or password");
    }

    @Test
    void loginWithUnknownEmailThrowsBadCredentialsExceptionAndCallsMatchesOnDummyHash() {
        when(userRepository.findByEmailIgnoreCase("unknown@example.com")).thenReturn(Optional.empty());

        LoginRequest request = new LoginRequest("unknown@example.com", "anyPassword");

        assertThatThrownBy(() -> authService.login(request))
                .isInstanceOf(BadCredentialsException.class)
                .hasMessage("Invalid email or password");

        verify(passwordEncoder).matches(eq("anyPassword"), anyString());
    }

    @Test
    void loginTrimsAndLowercasesEmailOnLookup() {
        User user = new User();
        user.setId(UUID.randomUUID());
        user.setName("Bob");
        user.setEmail("bob.smith@example.com");
        user.setPasswordHash(passwordEncoder.encode("correctPassword"));

        when(userRepository.findByEmailIgnoreCase("bob.smith@example.com")).thenReturn(Optional.of(user));
        when(jwtService.generateToken(user)).thenReturn("jwt-token-bob");

        LoginRequest request = new LoginRequest("   BOB.Smith@EXAMPLE.com   ", "correctPassword");
        authService.login(request);

        verify(userRepository).findByEmailIgnoreCase("bob.smith@example.com");
    }
}
