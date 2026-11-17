package com.reviewmetrics.web.dto;

import java.math.BigDecimal;

public record TrendPointResponse(
        String date,
        BigDecimal rating
) {}
