package com.reviewmetrics.service;

import com.reviewmetrics.domain.Business;
import com.reviewmetrics.domain.RatingSnapshot;
import com.reviewmetrics.domain.Review;
import com.reviewmetrics.exception.ResourceNotFoundException;
import com.reviewmetrics.repository.AiSummaryRepository;
import com.reviewmetrics.repository.BusinessRepository;
import com.reviewmetrics.repository.RatingSnapshotRepository;
import com.reviewmetrics.repository.ReviewRepository;
import com.reviewmetrics.web.dto.AiSummaryResponse;
import com.reviewmetrics.web.dto.BusinessDetailResponse;
import com.reviewmetrics.web.dto.BusinessSummaryResponse;
import com.reviewmetrics.web.dto.ReviewResponse;
import com.reviewmetrics.web.dto.TrendPointResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class BusinessService {

    private static final int PAGE_SIZE = 20;
    private static final Sort DEFAULT_SORT = Sort.by(Sort.Direction.ASC, "name");

    private final BusinessRepository businessRepository;
    private final ReviewRepository reviewRepository;
    private final RatingSnapshotRepository ratingSnapshotRepository;
    private final AiSummaryRepository aiSummaryRepository;

    public BusinessService(BusinessRepository businessRepository,
                           ReviewRepository reviewRepository,
                           RatingSnapshotRepository ratingSnapshotRepository,
                           AiSummaryRepository aiSummaryRepository) {
        this.businessRepository = businessRepository;
        this.reviewRepository = reviewRepository;
        this.ratingSnapshotRepository = ratingSnapshotRepository;
        this.aiSummaryRepository = aiSummaryRepository;
    }

    public List<BusinessSummaryResponse> search(String query) {
        String trimmedQuery = query != null ? query.trim() : "";
        PageRequest pageRequest = PageRequest.of(0, PAGE_SIZE, DEFAULT_SORT);

        Page<Business> page;
        if (trimmedQuery.isEmpty()) {
            page = businessRepository.findAll(pageRequest);
        } else {
            page = businessRepository.findByNameContainingIgnoreCase(trimmedQuery, pageRequest);
        }

        return page.getContent().stream()
                .map(this::toSummaryResponse)
                .toList();
    }

    public BusinessDetailResponse getDetail(String placeId) {
        Business business = businessRepository.findByPlaceId(placeId)
                .orElseThrow(() -> new ResourceNotFoundException("Business not found"));

        UUID businessId = business.getId();

        // 1. Reviews: newest first, capped at 50
        List<Review> reviews = reviewRepository.findByBusinessIdOrderByPublishedAtDesc(
                businessId,
                PageRequest.of(0, 50)
        );
        List<ReviewResponse> reviewResponses = reviews.stream()
                .map(r -> new ReviewResponse(
                        r.getAuthorName(),
                        r.getRating(),
                        r.getText(),
                        r.getPublishedAt()
                ))
                .toList();

        // 2. Rating breakdown: from grouped count (keys 1..5)
        Map<Integer, Long> ratingBreakdown = new LinkedHashMap<>();
        for (int i = 1; i <= 5; i++) {
            ratingBreakdown.put(i, 0L);
        }
        List<Object[]> groupedCounts = reviewRepository.countReviewsGroupedByRating(businessId);
        for (Object[] row : groupedCounts) {
            if (row != null && row.length >= 2 && row[0] != null && row[1] != null) {
                int rating = ((Number) row[0]).intValue();
                long count = ((Number) row[1]).longValue();
                if (rating >= 1 && rating <= 5) {
                    ratingBreakdown.put(rating, count);
                }
            }
        }

        // 3. Trend: last 90 snapshots re-sorted ascending by date
        List<RatingSnapshot> snapshots = ratingSnapshotRepository.findByBusinessIdOrderBySnapshotDateDesc(
                businessId,
                PageRequest.of(0, 90)
        );
        List<TrendPointResponse> trend = snapshots.stream()
                .sorted(Comparator.comparing(RatingSnapshot::getSnapshotDate))
                .map(s -> new TrendPointResponse(s.getSnapshotDate().toString(), s.getRating()))
                .toList();

        // 4. Summary: from AiSummaryRepository.findByBusinessId, mapped to DTO (null if none)
        AiSummaryResponse summary = aiSummaryRepository.findByBusinessId(businessId)
                .map(s -> new AiSummaryResponse(
                        s.getSentiment(),
                        s.getSentimentScore(),
                        s.getTopPraises(),
                        s.getTopComplaints(),
                        s.getGeneratedAt()
                ))
                .orElse(null);

        return new BusinessDetailResponse(
                business.getPlaceId(),
                business.getName(),
                business.getAddress(),
                business.getRating(),
                business.getReviewCount(),
                summary,
                ratingBreakdown,
                trend,
                reviewResponses
        );
    }

    private BusinessSummaryResponse toSummaryResponse(Business business) {
        return new BusinessSummaryResponse(
                business.getPlaceId(),
                business.getName(),
                business.getAddress(),
                business.getRating(),
                business.getReviewCount()
        );
    }
}
