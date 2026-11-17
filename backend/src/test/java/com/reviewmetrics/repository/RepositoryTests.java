package com.reviewmetrics.repository;

import com.reviewmetrics.domain.Bookmark;
import com.reviewmetrics.domain.BookmarkId;
import com.reviewmetrics.domain.Business;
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
}
