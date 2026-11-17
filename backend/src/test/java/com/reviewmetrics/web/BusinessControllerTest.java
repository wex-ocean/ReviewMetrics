package com.reviewmetrics.web;

import com.reviewmetrics.config.JwtConfig;
import com.reviewmetrics.config.SecurityConfig;
import com.reviewmetrics.exception.GlobalExceptionHandler;
import com.reviewmetrics.security.CustomAccessDeniedHandler;
import com.reviewmetrics.security.CustomAuthenticationEntryPoint;
import com.reviewmetrics.service.BusinessService;
import com.reviewmetrics.web.dto.BusinessSummaryResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;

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
}
