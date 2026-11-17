package com.reviewmetrics.repository;

import com.reviewmetrics.domain.RatingSnapshot;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RatingSnapshotRepository extends JpaRepository<RatingSnapshot, UUID> {

    List<RatingSnapshot> findByBusinessIdOrderBySnapshotDateAsc(UUID businessId);

    List<RatingSnapshot> findByBusinessIdOrderBySnapshotDateDesc(UUID businessId, Pageable pageable);

    Optional<RatingSnapshot> findByBusinessIdAndSnapshotDate(UUID businessId, LocalDate snapshotDate);
}
