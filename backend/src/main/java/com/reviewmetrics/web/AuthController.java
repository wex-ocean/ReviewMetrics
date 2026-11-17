package com.reviewmetrics.web;

import com.reviewmetrics.service.AuthService;
import com.reviewmetrics.web.dto.AuthResponse;
import com.reviewmetrics.web.dto.LoginRequest;
import com.reviewmetrics.web.dto.RegisterRequest;
import jakarta.validation.Valid;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final ObjectProvider<AuthService> authServiceProvider;

    public AuthController(ObjectProvider<AuthService> authServiceProvider) {
        this.authServiceProvider = authServiceProvider;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthResponse register(@Valid @RequestBody RegisterRequest request) {
        AuthService authService = authServiceProvider.getIfAvailable();
        if (authService == null) {
            throw new IllegalStateException("AuthService is not available");
        }
        return authService.register(request);
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        AuthService authService = authServiceProvider.getIfAvailable();
        if (authService == null) {
            throw new IllegalStateException("AuthService is not available");
        }
        return authService.login(request);
    }
}
