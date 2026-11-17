package com.reviewmetrics.repository;

import com.reviewmetrics.domain.Bookmark;
import com.reviewmetrics.domain.BookmarkId;
import com.reviewmetrics.domain.Business;
import com.reviewmetrics.domain.RatingSnapshot;
import com.reviewmetrics.domain.Review;
import com.reviewmetrics.domain.User;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Transactional
class RepositoryTests {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private BusinessRepository businessRepository;

    @Autowired
    private BookmarkRepository bookmarkRepository;

    @Autowired
    private ReviewRepository reviewRepository;

    @Autowired
    private RatingSnapshotRepository ratingSnapshotRepository;

    @Test
    void testSaveAndFindEntities() {
        // 1. Save and verify User
        User user = new User();
        user.setName("John Doe");
        user.setEmail("John.Doe@Example.com");
        user.setPasswordHash("secretHash123");
        user = userRepository.save(user);

        Optional<User> foundUser = userRepository.findByEmailIgnoreCase("john.doe@example.com");
        assertThat(foundUser).isPresent();
        assertThat(foundUser.get().getName()).isEqualTo("John Doe");
        assertThat(userRepository.existsByEmailIgnoreCase("JOHN.DOE@EXAMPLE.COM")).isTrue();

        // 2. Save and verify Business
        Business business = new Business();
        business.setPlaceId("place_test_12345");
        business.setName("Central Cafe");
        business.setAddress("456 Market St");
        business.setRating(new BigDecimal("4.8"));
        business.setReviewCount(42);
        business = businessRepository.save(business);

        Optional<Business> foundBusiness = businessRepository.findByPlaceId("place_test_12345");
        assertThat(foundBusiness).isPresent();
        assertThat(foundBusiness.get().getName()).isEqualTo("Central Cafe");

        // 3. Save and verify Bookmark
        BookmarkId bookmarkId = new BookmarkId(user.getId(), business.getId());
        Bookmark bookmark = new Bookmark();
        bookmark.setId(bookmarkId);
        bookmark.setUser(user);
        bookmark.setBusiness(business);
        bookmarkRepository.save(bookmark);

        assertThat(bookmarkRepository.existsById(bookmarkId)).isTrue();
    }

    @Test
    void testFindByNameContainingIgnoreCaseWithPageableAndSpecialCharacters() {
        Business b1 = new Business();
        b1.setPlaceId("place_100_percent");
        b1.setName("Cafe 100% Organic");
        b1.setRating(new BigDecimal("4.5"));
        b1.setReviewCount(10);
        businessRepository.save(b1);

        Business b2 = new Business();
        b2.setPlaceId("place_1000");
        b2.setName("Cafe 1000 Delights");
        b2.setRating(new BigDecimal("4.0"));
        b2.setReviewCount(20);
        businessRepository.save(b2);

        Business b3 = new Business();
        b3.setPlaceId("place_underscore");
        b3.setName("Super_Mart");
        b3.setRating(new BigDecimal("4.2"));
        b3.setReviewCount(15);
        businessRepository.save(b3);

        Business b4 = new Business();
        b4.setPlaceId("place_letter");
        b4.setName("SuperXMart");
        b4.setRating(new BigDecimal("3.8"));
        b4.setReviewCount(5);
        businessRepository.save(b4);

        // Case-insensitive partial match
        Page<Business> partialMatch = businessRepository.findByNameContainingIgnoreCase("cafe", PageRequest.of(0, 10, Sort.by("name")));
        assertThat(partialMatch.getContent()).extracting(Business::getName)
                .containsExactly("Cafe 100% Organic", "Cafe 1000 Delights");

        // % treated literally
        Page<Business> percentMatch = businessRepository.findByNameContainingIgnoreCase("100%", PageRequest.of(0, 10));
        assertThat(percentMatch.getContent()).extracting(Business::getName)
                .containsExactly("Cafe 100% Organic");

        // _ treated literally
        Page<Business> underscoreMatch = businessRepository.findByNameContainingIgnoreCase("Super_", PageRequest.of(0, 10));
        assertThat(underscoreMatch.getContent()).extracting(Business::getName)
                .containsExactly("Super_Mart");
    }

    @Test
    void testGroupedRatingCountAndPagedReviewsAndSnapshots() {
        Business business = new Business();
        business.setPlaceId("place_detail_test");
        business.setName("Detail Test Cafe");
        business.setRating(new BigDecimal("4.0"));
        business.setReviewCount(3);
        business = businessRepository.save(business);

        Instant t1 = Instant.parse("2026-01-01T10:00:00Z");
        Instant t2 = Instant.parse("2026-01-02T10:00:00Z");
        Instant t3 = Instant.parse("2026-01-03T10:00:00Z");

        Review r1 = new Review();
        r1.setBusiness(business);
        r1.setAuthorName("User1");
        r1.setRating((short) 5);
        r1.setPublishedAt(t1);
        reviewRepository.save(r1);

        Review r2 = new Review();
        r2.setBusiness(business);
        r2.setAuthorName("User2");
        r2.setRating((short) 5);
        r2.setPublishedAt(t2);
        reviewRepository.save(r2);

        Review r3 = new Review();
        r3.setBusiness(business);
        r3.setAuthorName("User3");
        r3.setRating((short) 3);
        r3.setPublishedAt(t3);
        reviewRepository.save(r3);

        // Grouped count by rating
        List<Object[]> grouped = reviewRepository.countReviewsGroupedByRating(business.getId());
        Map<Integer, Long> counts = new HashMap<>();
        for (Object[] row : grouped) {
            counts.put(((Number) row[0]).intValue(), ((Number) row[1]).longValue());
        }
        assertThat(counts.get(5)).isEqualTo(2L);
        assertThat(counts.get(3)).isEqualTo(1L);

        // Paged reviews: newest first and respects limit
        List<Review> pagedReviews = reviewRepository.findByBusinessIdOrderByPublishedAtDesc(
                business.getId(),
                PageRequest.of(0, 2)
        );
        assertThat(pagedReviews).hasSize(2);
        assertThat(pagedReviews.get(0).getAuthorName()).isEqualTo("User3"); // newest
        assertThat(pagedReviews.get(1).getAuthorName()).isEqualTo("User2");

        // Paged snapshots: newest first and respects limit
        LocalDate d1 = LocalDate.of(2026, 1, 1);
        LocalDate d2 = LocalDate.of(2026, 1, 2);
        LocalDate d3 = LocalDate.of(2026, 1, 3);

        RatingSnapshot s1 = new RatingSnapshot();
        s1.setBusiness(business);
        s1.setSnapshotDate(d1);
        s1.setRating(new BigDecimal("4.0"));
        s1.setReviewCount(1);
        ratingSnapshotRepository.save(s1);

        RatingSnapshot s2 = new RatingSnapshot();
        s2.setBusiness(business);
        s2.setSnapshotDate(d2);
        s2.setRating(new BigDecimal("4.1"));
        s2.setReviewCount(2);
        ratingSnapshotRepository.save(s2);

        RatingSnapshot s3 = new RatingSnapshot();
        s3.setBusiness(business);
        s3.setSnapshotDate(d3);
        s3.setRating(new BigDecimal("4.2"));
        s3.setReviewCount(3);
        ratingSnapshotRepository.save(s3);

        List<RatingSnapshot> pagedSnapshots = ratingSnapshotRepository.findByBusinessIdOrderBySnapshotDateDesc(
                business.getId(),
                PageRequest.of(0, 2)
        );
        assertThat(pagedSnapshots).hasSize(2);
        assertThat(pagedSnapshots.get(0).getSnapshotDate()).isEqualTo(d3); // newest first
        assertThat(pagedSnapshots.get(1).getSnapshotDate()).isEqualTo(d2);
    }
}
