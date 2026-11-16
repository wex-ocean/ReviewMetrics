package com.reviewmetrics.repository;

import com.reviewmetrics.domain.Review;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ReviewRepository extends JpaRepository<Review, UUID> {

    List<Review> findByBusinessIdOrderByPublishedAtDesc(UUID businessId);
}
