package com.reviewmetrics.web.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record AiSummaryResponse(
        String sentiment,
        BigDecimal score,
        List<String> praises,
        List<String> complaints,
        Instant generatedAt
) {}
