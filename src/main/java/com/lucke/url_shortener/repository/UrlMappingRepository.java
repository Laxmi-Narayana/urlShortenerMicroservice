package com.lucke.url_shortener.repository;

import com.lucke.url_shortener.model.entity.UrlMapping;
import io.lettuce.core.dynamic.annotation.Param;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UrlMappingRepository extends JpaRepository<UrlMapping, String> {

    Optional<UrlMapping> findByShortCode(String shortCode);

    Optional<UrlMapping> findByUserIdAndShortCode(String userId, String shortCode);

    Page<UrlMapping> findByUserIdOrderByCreatedAtDesc(String userId, Pageable pageable);

    boolean existsByShortCode(String shortCode);

    @Modifying
    @Query("UPDATE UrlMapping u SET u.clickCount = u.clickCount + 1 WHERE u.shortCode = :shortCode")
    void incrementClickCount(@Param("shortCode") String shortCode);

    @Modifying
    @Query("UPDATE UrlMapping u SET u.clickCount = u.clickCount + :delta WHERE u.shortCode = :shortCode")
    void incrementClickCountBy(@Param("shortCode") String shortCode,
                               @Param("delta") long delta);
}