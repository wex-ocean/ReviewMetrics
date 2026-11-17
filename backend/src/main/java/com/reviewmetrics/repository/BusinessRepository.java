package com.reviewmetrics.repository;

import com.reviewmetrics.domain.Business;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface BusinessRepository extends JpaRepository<Business, UUID> {

    Optional<Business> findByPlaceId(String placeId);

    List<Business> findByNameContainingIgnoreCase(String name);

    Page<Business> findByNameContainingIgnoreCase(String name, Pageable pageable);
}
