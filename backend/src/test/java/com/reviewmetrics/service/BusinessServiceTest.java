package com.reviewmetrics.service;

import com.reviewmetrics.domain.AiSummary;
import com.reviewmetrics.domain.Business;
import com.reviewmetrics.domain.RatingSnapshot;
import com.reviewmetrics.domain.Review;
import com.reviewmetrics.exception.ResourceNotFoundException;
import com.reviewmetrics.repository.AiSummaryRepository;
import com.reviewmetrics.repository.BusinessRepository;
import com.reviewmetrics.repository.RatingSnapshotRepository;
import com.reviewmetrics.repository.ReviewRepository;
import com.reviewmetrics.web.dto.BusinessDetailResponse;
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
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BusinessServiceTest {

    @Mock
    private BusinessRepository businessRepository;

    @Mock
    private ReviewRepository reviewRepository;

    @Mock
    private RatingSnapshotRepository ratingSnapshotRepository;

    @Mock
    private AiSummaryRepository aiSummaryRepository;

    private BusinessService businessService;

    @BeforeEach
    void setUp() {
        businessService = new BusinessService(
                businessRepository,
                reviewRepository,
                ratingSnapshotRepository,
                aiSummaryRepository
        );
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

    @Test
    void getDetailMapsAllPartsCorrectly() {
        UUID businessId = UUID.randomUUID();
        Business business = new Business();
        business.setId(businessId);
        business.setPlaceId("place-xyz");
        business.setName("Mountain View Cafe");
        business.setAddress("Pokhara");
        business.setRating(new BigDecimal("4.6"));
        business.setReviewCount(150);

        when(businessRepository.findByPlaceId("place-xyz")).thenReturn(Optional.of(business));

        // Mock reviews
        Review review = new Review();
        review.setId(UUID.randomUUID());
        review.setAuthorName("John");
        review.setRating((short) 5);
        review.setText("Great place");
        review.setPublishedAt(Instant.parse("2026-05-01T12:00:00Z"));
        when(reviewRepository.findByBusinessIdOrderByPublishedAtDesc(eq(businessId), any(PageRequest.class)))
                .thenReturn(List.of(review));

        // Mock rating breakdown
        Object[] groupRow = new Object[]{ (short) 5, 10L };
        List<Object[]> groupedList = new ArrayList<>();
        groupedList.add(groupRow);
        when(reviewRepository.countReviewsGroupedByRating(businessId)).thenReturn(groupedList);

        // Mock snapshots
        RatingSnapshot s1 = new RatingSnapshot();
        s1.setSnapshotDate(LocalDate.of(2026, 4, 1));
        s1.setRating(new BigDecimal("4.5"));
        when(ratingSnapshotRepository.findByBusinessIdOrderBySnapshotDateDesc(eq(businessId), any(PageRequest.class)))
                .thenReturn(List.of(s1));

        // Mock AI summary
        AiSummary summary = new AiSummary();
        summary.setSentiment("positive");
        summary.setSentimentScore(new BigDecimal("0.850"));
        summary.setTopPraises(List.of("View", "Coffee"));
        summary.setTopComplaints(List.of("Parking"));
        summary.setGeneratedAt(Instant.parse("2026-05-01T08:00:00Z"));
        when(aiSummaryRepository.findByBusinessId(businessId)).thenReturn(Optional.of(summary));

        BusinessDetailResponse detail = businessService.getDetail("place-xyz");

        assertThat(detail.placeId()).isEqualTo("place-xyz");
        assertThat(detail.name()).isEqualTo("Mountain View Cafe");
        assertThat(detail.address()).isEqualTo("Pokhara");
        assertThat(detail.rating()).isEqualByComparingTo("4.6");
        assertThat(detail.reviewCount()).isEqualTo(150);
        assertThat(detail.totalReviews()).isEqualTo(150);

        assertThat(detail.reviews()).hasSize(1);
        assertThat(detail.reviews().get(0).author()).isEqualTo("John");
        assertThat(detail.reviews().get(0).rating()).isEqualTo(5);
        assertThat(detail.reviews().get(0).text()).isEqualTo("Great place");

        assertThat(detail.ratingBreakdown()).containsKeys(1, 2, 3, 4, 5);
        assertThat(detail.ratingBreakdown().get(5)).isEqualTo(10L);
        assertThat(detail.ratingBreakdown().get(1)).isEqualTo(0L);

        assertThat(detail.trend()).hasSize(1);
        assertThat(detail.trend().get(0).date()).isEqualTo("2026-04-01");

        assertThat(detail.summary()).isNotNull();
        assertThat(detail.summary().sentiment()).isEqualTo("positive");
        assertThat(detail.summary().score()).isEqualByComparingTo("0.850");
        assertThat(detail.summary().praises()).containsExactly("View", "Coffee");
        assertThat(detail.summary().complaints()).containsExactly("Parking");
    }

    @Test
    void getDetailBreakdownHasAllKeys1To5WithZerosFilledIn() {
        UUID businessId = UUID.randomUUID();
        Business business = new Business();
        business.setId(businessId);
        business.setPlaceId("place-breakdown");
        business.setName("Breakdown Cafe");
        business.setReviewCount(0);

        when(businessRepository.findByPlaceId("place-breakdown")).thenReturn(Optional.of(business));
        when(reviewRepository.findByBusinessIdOrderByPublishedAtDesc(eq(businessId), any(PageRequest.class)))
                .thenReturn(List.of());
        when(reviewRepository.countReviewsGroupedByRating(businessId)).thenReturn(List.of());
        when(ratingSnapshotRepository.findByBusinessIdOrderBySnapshotDateDesc(eq(businessId), any(PageRequest.class)))
                .thenReturn(List.of());
        when(aiSummaryRepository.findByBusinessId(businessId)).thenReturn(Optional.empty());

        BusinessDetailResponse detail = businessService.getDetail("place-breakdown");

        assertThat(detail.ratingBreakdown()).containsOnlyKeys(1, 2, 3, 4, 5);
        assertThat(detail.ratingBreakdown().get(1)).isEqualTo(0L);
        assertThat(detail.ratingBreakdown().get(2)).isEqualTo(0L);
        assertThat(detail.ratingBreakdown().get(3)).isEqualTo(0L);
        assertThat(detail.ratingBreakdown().get(4)).isEqualTo(0L);
        assertThat(detail.ratingBreakdown().get(5)).isEqualTo(0L);
    }

    @Test
    void getDetailTrendIsAscending() {
        UUID businessId = UUID.randomUUID();
        Business business = new Business();
        business.setId(businessId);
        business.setPlaceId("place-trend");
        business.setName("Trend Cafe");

        when(businessRepository.findByPlaceId("place-trend")).thenReturn(Optional.of(business));
        when(reviewRepository.findByBusinessIdOrderByPublishedAtDesc(eq(businessId), any(PageRequest.class)))
                .thenReturn(List.of());
        when(reviewRepository.countReviewsGroupedByRating(businessId)).thenReturn(List.of());
        when(aiSummaryRepository.findByBusinessId(businessId)).thenReturn(Optional.empty());

        RatingSnapshot s1 = new RatingSnapshot();
        s1.setSnapshotDate(LocalDate.of(2026, 3, 1));
        s1.setRating(new BigDecimal("4.5"));

        RatingSnapshot s2 = new RatingSnapshot();
        s2.setSnapshotDate(LocalDate.of(2026, 2, 1));
        s2.setRating(new BigDecimal("4.4"));

        RatingSnapshot s3 = new RatingSnapshot();
        s3.setSnapshotDate(LocalDate.of(2026, 1, 1));
        s3.setRating(new BigDecimal("4.3"));

        // Repository returns newest first
        when(ratingSnapshotRepository.findByBusinessIdOrderBySnapshotDateDesc(eq(businessId), any(PageRequest.class)))
                .thenReturn(List.of(s1, s2, s3));

        BusinessDetailResponse detail = businessService.getDetail("place-trend");

        // Service must re-sort ascending by date
        assertThat(detail.trend()).extracting(t -> t.date())
                .containsExactly("2026-01-01", "2026-02-01", "2026-03-01");
    }

    @Test
    void getDetailReviewsCappedAt50() {
        UUID businessId = UUID.randomUUID();
        Business business = new Business();
        business.setId(businessId);
        business.setPlaceId("place-capped");
        business.setName("Capped Cafe");

        when(businessRepository.findByPlaceId("place-capped")).thenReturn(Optional.of(business));
        when(reviewRepository.findByBusinessIdOrderByPublishedAtDesc(eq(businessId), any(PageRequest.class)))
                .thenReturn(List.of());
        when(reviewRepository.countReviewsGroupedByRating(businessId)).thenReturn(List.of());
        when(ratingSnapshotRepository.findByBusinessIdOrderBySnapshotDateDesc(eq(businessId), any(PageRequest.class)))
                .thenReturn(List.of());
        when(aiSummaryRepository.findByBusinessId(businessId)).thenReturn(Optional.empty());

        businessService.getDetail("place-capped");

        ArgumentCaptor<PageRequest> pageCaptor = ArgumentCaptor.forClass(PageRequest.class);
        verify(reviewRepository).findByBusinessIdOrderByPublishedAtDesc(eq(businessId), pageCaptor.capture());

        assertThat(pageCaptor.getValue().getPageSize()).isEqualTo(50);
        assertThat(pageCaptor.getValue().getPageNumber()).isEqualTo(0);
    }

    @Test
    void getDetailMissingSummaryGivesNull() {
        UUID businessId = UUID.randomUUID();
        Business business = new Business();
        business.setId(businessId);
        business.setPlaceId("place-no-summary");
        business.setName("No Summary Cafe");

        when(businessRepository.findByPlaceId("place-no-summary")).thenReturn(Optional.of(business));
        when(reviewRepository.findByBusinessIdOrderByPublishedAtDesc(eq(businessId), any(PageRequest.class)))
                .thenReturn(List.of());
        when(reviewRepository.countReviewsGroupedByRating(businessId)).thenReturn(List.of());
        when(ratingSnapshotRepository.findByBusinessIdOrderBySnapshotDateDesc(eq(businessId), any(PageRequest.class)))
                .thenReturn(List.of());
        when(aiSummaryRepository.findByBusinessId(businessId)).thenReturn(Optional.empty());

        BusinessDetailResponse detail = businessService.getDetail("place-no-summary");

        assertThat(detail.summary()).isNull();
    }

    @Test
    void getDetailUnknownPlaceIdThrowsResourceNotFoundException() {
        when(businessRepository.findByPlaceId("non-existent-place")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> businessService.getDetail("non-existent-place"))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Business not found");
    }
}
