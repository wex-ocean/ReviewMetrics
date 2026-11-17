package com.reviewmetrics.web;

import com.reviewmetrics.service.BusinessService;
import com.reviewmetrics.web.dto.BusinessDetailResponse;
import com.reviewmetrics.web.dto.BusinessSummaryResponse;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/businesses")
@Validated
public class BusinessController {

    private final ObjectProvider<BusinessService> businessServiceProvider;

    public BusinessController(ObjectProvider<BusinessService> businessServiceProvider) {
        this.businessServiceProvider = businessServiceProvider;
    }

    @GetMapping
    public List<BusinessSummaryResponse> getBusinesses(
            @RequestParam(name = "query", required = false)
            @Size(max = 100, message = "Query must not exceed 100 characters")
            String query) {
        BusinessService businessService = businessServiceProvider.getIfAvailable();
        if (businessService == null) {
            throw new IllegalStateException("BusinessService is not available");
        }
        return businessService.search(query);
    }

    @GetMapping("/{placeId}")
    public BusinessDetailResponse getBusinessDetail(
            @PathVariable("placeId")
            @Pattern(regexp = "^[A-Za-z0-9_-]{1,255}$", message = "Invalid place ID format")
            String placeId) {
        BusinessService businessService = businessServiceProvider.getIfAvailable();
        if (businessService == null) {
            throw new IllegalStateException("BusinessService is not available");
        }
        return businessService.getDetail(placeId);
    }
}
