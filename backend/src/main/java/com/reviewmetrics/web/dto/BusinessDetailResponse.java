package com.reviewmetrics.web.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public record BusinessDetailResponse(
        String placeId,
        String name,
        String address,
        BigDecimal rating,
        int totalReviews,
        int reviewCount,
        AiSummaryResponse summary,
        Map<Integer, Long> ratingBreakdown,
        List<TrendPointResponse> trend,
        List<ReviewResponse> reviews
) {
    public BusinessDetailResponse(
            String placeId,
            String name,
            String address,
            BigDecimal rating,
            int count,
            AiSummaryResponse summary,
            Map<Integer, Long> ratingBreakdown,
            List<TrendPointResponse> trend,
            List<ReviewResponse> reviews
    ) {
        this(placeId, name, address, rating, count, count, summary, ratingBreakdown, trend, reviews);
    }
}
