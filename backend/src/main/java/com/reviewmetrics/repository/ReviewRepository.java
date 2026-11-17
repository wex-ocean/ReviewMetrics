package com.reviewmetrics.repository;

import com.reviewmetrics.domain.Review;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface ReviewRepository extends JpaRepository<Review, UUID> {

    List<Review> findByBusinessIdOrderByPublishedAtDesc(UUID businessId);

    List<Review> findByBusinessIdOrderByPublishedAtDesc(UUID businessId, Pageable pageable);

    @Query("SELECT r.rating, COUNT(r) FROM Review r WHERE r.business.id = :businessId GROUP BY r.rating")
    List<Object[]> countReviewsGroupedByRating(@Param("businessId") UUID businessId);
}
