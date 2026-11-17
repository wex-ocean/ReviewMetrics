package com.reviewmetrics.service;

import com.reviewmetrics.domain.Business;
import com.reviewmetrics.repository.BusinessRepository;
import com.reviewmetrics.web.dto.BusinessSummaryResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BusinessServiceTest {

    @Mock
    private BusinessRepository businessRepository;

    private BusinessService businessService;

    @BeforeEach
    void setUp() {
        businessService = new BusinessService(businessRepository);
    }

    @Test
    void blankQueryReturnsAllCappedAt20AndSortedByNameAscending() {
        Business business = new Business();
        business.setId(UUID.randomUUID());
        business.setPlaceId("place-1");
        business.setName("Alpha Cafe");
        business.setAddress("123 Main St");
        business.setRating(new BigDecimal("4.5"));
        business.setReviewCount(100);

        Page<Business> page = new PageImpl<>(List.of(business));
        when(businessRepository.findAll(any(PageRequest.class))).thenReturn(page);

        List<BusinessSummaryResponse> resultsNull = businessService.search(null);
        List<BusinessSummaryResponse> resultsBlank = businessService.search("   ");

        assertThat(resultsNull).hasSize(1);
        assertThat(resultsBlank).hasSize(1);

        ArgumentCaptor<PageRequest> pageRequestCaptor = ArgumentCaptor.forClass(PageRequest.class);
        verify(businessRepository, org.mockito.Mockito.atLeastOnce()).findAll(pageRequestCaptor.capture());

        PageRequest capturedRequest = pageRequestCaptor.getValue();
        assertThat(capturedRequest.getPageNumber()).isEqualTo(0);
        assertThat(capturedRequest.getPageSize()).isEqualTo(20);
        assertThat(capturedRequest.getSort().getOrderFor("name")).isNotNull();
        assertThat(capturedRequest.getSort().getOrderFor("name").getDirection()).isEqualTo(Sort.Direction.ASC);
    }

    @Test
    void nonBlankQuerySearchesByTrimmedName() {
        Business business = new Business();
        business.setId(UUID.randomUUID());
        business.setPlaceId("place-2");
        business.setName("Beta Brew");
        business.setAddress("456 Market St");
        business.setRating(new BigDecimal("4.8"));
        business.setReviewCount(250);

        Page<Business> page = new PageImpl<>(List.of(business));
        when(businessRepository.findByNameContainingIgnoreCase(eq("Beta Brew"), any(PageRequest.class)))
                .thenReturn(page);

        List<BusinessSummaryResponse> results = businessService.search("   Beta Brew   ");

        assertThat(results).hasSize(1);
        verify(businessRepository).findByNameContainingIgnoreCase(eq("Beta Brew"), any(PageRequest.class));
    }

    @Test
    void entitiesAreMappedToDtos() {
        Business business = new Business();
        business.setId(UUID.randomUUID());
        business.setPlaceId("place-10");
        business.setName("Himalayan Brew");
        business.setAddress("Thamel, Kathmandu");
        business.setRating(new BigDecimal("4.9"));
        business.setReviewCount(350);

        when(businessRepository.findAll(any(PageRequest.class))).thenReturn(new PageImpl<>(List.of(business)));

        List<BusinessSummaryResponse> results = businessService.search("");

        assertThat(results).hasSize(1);
        BusinessSummaryResponse dto = results.get(0);
        assertThat(dto.placeId()).isEqualTo("place-10");
        assertThat(dto.name()).isEqualTo("Himalayan Brew");
        assertThat(dto.address()).isEqualTo("Thamel, Kathmandu");
        assertThat(dto.rating()).isEqualByComparingTo("4.9");
        assertThat(dto.reviewCount()).isEqualTo(350);
        assertThat(dto.totalReviews()).isEqualTo(350);
    }
}
