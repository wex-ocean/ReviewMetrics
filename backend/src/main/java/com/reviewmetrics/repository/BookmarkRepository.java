package com.reviewmetrics.repository;

import com.reviewmetrics.domain.Bookmark;
import com.reviewmetrics.domain.BookmarkId;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface BookmarkRepository extends JpaRepository<Bookmark, BookmarkId> {

    List<Bookmark> findByIdUserId(UUID userId);

    void deleteByIdUserIdAndIdBusinessId(UUID userId, UUID businessId);
}
