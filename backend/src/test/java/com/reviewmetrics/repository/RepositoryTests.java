package com.reviewmetrics.repository;

import com.reviewmetrics.domain.Bookmark;
import com.reviewmetrics.domain.BookmarkId;
import com.reviewmetrics.domain.Business;
import com.reviewmetrics.domain.User;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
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
}
