package com.reviewmetrics.web.dto;

public record AuthResponse(
        String token,
        UserResponse user
) {}
