package com.reviewmetrics.web.dto;

import java.math.BigDecimal;

public record BusinessSummaryResponse(
        String placeId,
        String name,
        String address,
        BigDecimal rating,
        int totalReviews,
        int reviewCount
) {
    public BusinessSummaryResponse(String placeId, String name, String address, BigDecimal rating, int reviewCount) {
        this(placeId, name, address, rating, reviewCount, reviewCount);
    }
}
