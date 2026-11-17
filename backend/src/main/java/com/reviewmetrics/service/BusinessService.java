package com.reviewmetrics.service;

import com.reviewmetrics.domain.Business;
import com.reviewmetrics.repository.BusinessRepository;
import com.reviewmetrics.web.dto.BusinessSummaryResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class BusinessService {

    private static final int PAGE_SIZE = 20;
    private static final Sort DEFAULT_SORT = Sort.by(Sort.Direction.ASC, "name");

    private final BusinessRepository businessRepository;

    public BusinessService(BusinessRepository businessRepository) {
        this.businessRepository = businessRepository;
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
