package com.reviewmetrics.web.dto;

import java.time.Instant;

public record ReviewResponse(
        String author,
        int rating,
        String text,
        Instant publishedAt
) {}
