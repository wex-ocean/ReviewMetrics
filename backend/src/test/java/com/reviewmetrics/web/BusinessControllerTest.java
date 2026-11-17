package com.reviewmetrics.web;

import com.reviewmetrics.config.JwtConfig;
import com.reviewmetrics.config.SecurityConfig;
import com.reviewmetrics.exception.GlobalExceptionHandler;
import com.reviewmetrics.exception.ResourceNotFoundException;
import com.reviewmetrics.security.CustomAccessDeniedHandler;
import com.reviewmetrics.security.CustomAuthenticationEntryPoint;
import com.reviewmetrics.service.BusinessService;
import com.reviewmetrics.web.dto.AiSummaryResponse;
import com.reviewmetrics.web.dto.BusinessDetailResponse;
import com.reviewmetrics.web.dto.BusinessSummaryResponse;
import com.reviewmetrics.web.dto.ReviewResponse;
import com.reviewmetrics.web.dto.TrendPointResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(BusinessController.class)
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
class BusinessControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private BusinessService businessService;

    @Test
    void getBusinessesWithoutTokenReturns200WithArray() throws Exception {
        BusinessSummaryResponse item = new BusinessSummaryResponse(
                "place-1",
                "Himalayan Brew",
                "Kathmandu",
                new BigDecimal("4.5"),
                100
        );
        when(businessService.search(any())).thenReturn(List.of(item));

        mockMvc.perform(get("/api/businesses"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$[0].placeId").value("place-1"))
                .andExpect(jsonPath("$[0].name").value("Himalayan Brew"))
                .andExpect(jsonPath("$[0].address").value("Kathmandu"))
                .andExpect(jsonPath("$[0].rating").value(4.5))
                .andExpect(jsonPath("$[0].reviewCount").value(100))
                .andExpect(jsonPath("$[0].totalReviews").value(100));
    }

    @Test
    void queryLongerThan100CharactersReturns400() throws Exception {
        String longQuery = "a".repeat(101);

        mockMvc.perform(get("/api/businesses").param("query", longQuery))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.fieldErrors").isArray());
    }

    @Test
    void responseContainsOnlyListFields() throws Exception {
        BusinessSummaryResponse item = new BusinessSummaryResponse(
                "place-1",
                "Himalayan Brew",
                "Kathmandu",
                new BigDecimal("4.5"),
                100
        );
        when(businessService.search(any())).thenReturn(List.of(item));

        mockMvc.perform(get("/api/businesses"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].placeId").exists())
                .andExpect(jsonPath("$[0].name").exists())
                .andExpect(jsonPath("$[0].address").exists())
                .andExpect(jsonPath("$[0].rating").exists())
                .andExpect(jsonPath("$[0].reviewCount").exists())
                .andExpect(jsonPath("$[0].totalReviews").exists())
                .andExpect(jsonPath("$[0].summary").doesNotExist())
                .andExpect(jsonPath("$[0].ratingBreakdown").doesNotExist())
                .andExpect(jsonPath("$[0].trend").doesNotExist())
                .andExpect(jsonPath("$[0].reviews").doesNotExist());
    }

    @Test
    void getBusinessDetailWithoutTokenReturns200WithAllExpectedFields() throws Exception {
        AiSummaryResponse summary = new AiSummaryResponse(
                "positive",
                new BigDecimal("0.85"),
                List.of("Great coffee"),
                List.of("Crowded"),
                Instant.parse("2026-05-01T10:00:00Z")
        );
        Map<Integer, Long> breakdown = Map.of(1, 0L, 2, 1L, 3, 2L, 4, 10L, 5, 20L);
        List<TrendPointResponse> trend = List.of(new TrendPointResponse("2026-04-01", new BigDecimal("4.5")));
        List<ReviewResponse> reviews = List.of(new ReviewResponse("Alice", 5, "Awesome", Instant.parse("2026-05-01T12:00:00Z")));

        BusinessDetailResponse detail = new BusinessDetailResponse(
                "place-123",
                "Cafe Delight",
                "123 Main St",
                new BigDecimal("4.8"),
                33,
                summary,
                breakdown,
                trend,
                reviews
        );

        when(businessService.getDetail("place-123")).thenReturn(detail);

        mockMvc.perform(get("/api/businesses/place-123"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.placeId").value("place-123"))
                .andExpect(jsonPath("$.name").value("Cafe Delight"))
                .andExpect(jsonPath("$.address").value("123 Main St"))
                .andExpect(jsonPath("$.rating").value(4.8))
                .andExpect(jsonPath("$.reviewCount").value(33))
                .andExpect(jsonPath("$.totalReviews").value(33))
                .andExpect(jsonPath("$.summary.sentiment").value("positive"))
                .andExpect(jsonPath("$.summary.score").value(0.85))
                .andExpect(jsonPath("$.summary.praises[0]").value("Great coffee"))
                .andExpect(jsonPath("$.summary.complaints[0]").value("Crowded"))
                .andExpect(jsonPath("$.ratingBreakdown['5']").value(20))
                .andExpect(jsonPath("$.ratingBreakdown['1']").value(0))
                .andExpect(jsonPath("$.trend[0].date").value("2026-04-01"))
                .andExpect(jsonPath("$.trend[0].rating").value(4.5))
                .andExpect(jsonPath("$.reviews[0].author").value("Alice"))
                .andExpect(jsonPath("$.reviews[0].rating").value(5))
                .andExpect(jsonPath("$.reviews[0].text").value("Awesome"));
    }

    @Test
    void getBusinessDetailNotFoundReturns404WithGenericJsonShape() throws Exception {
        when(businessService.getDetail("non-existent-place"))
                .thenThrow(new ResourceNotFoundException("Business not found"));

        mockMvc.perform(get("/api/businesses/non-existent-place"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.message").value("Business not found"))
                .andExpect(jsonPath("$.path").value("/api/businesses/non-existent-place"));
    }

    @Test
    void getBusinessDetailInvalidPlaceIdReturns400() throws Exception {
        // Contains invalid space and special characters
        mockMvc.perform(get("/api/businesses/invalid place!@#"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Validation failed"));
    }
}
