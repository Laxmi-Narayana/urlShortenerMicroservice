package com.lucke.url_shortener.service.impl;

import com.lucke.url_shortener.exception.AliasAlreadyExistsException;
import com.lucke.url_shortener.exception.UrlExpiredException;
import com.lucke.url_shortener.exception.UrlNotFoundException;
import com.lucke.url_shortener.model.dto.UrlMappingDTO;
import com.lucke.url_shortener.model.request.UrlMappingRequest;
import com.lucke.url_shortener.model.entity.UrlMapping;
import com.lucke.url_shortener.repository.UrlMappingRepository;
import com.lucke.url_shortener.service.ClickCountService;
import com.lucke.url_shortener.service.UrlMappingService;
import com.lucke.url_shortener.util.Base62Encoder;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Slf4j
@Service
@RequiredArgsConstructor
public class UrlMappingServiceImpl implements UrlMappingService {

    @Value("${app.base-url}")
    private String baseUrl;

    private final UrlMappingRepository repository;
    private final ClickCountService clickCountService;

    // ===================== GET =====================
    @Override
    @Transactional
    @Cacheable(value = "urlCache", key = "#shortCode")
    public UrlMappingDTO getPublicUrl(String shortCode) {

        UrlMapping url = repository.findByShortCode(shortCode)
                .orElseThrow(() -> new UrlNotFoundException("Short code not found"));

        if (isExpired(url)) {
            throw new UrlExpiredException("URL expired");
        }

        return toDTO(url);
    }

    // ===================== GET =====================
    @Override
    @Transactional
    @Cacheable(value = "urlCache", key = "#userId + '_' + #shortCode")
    public UrlMappingDTO getUserUrl(String userId, String shortCode) {

        UrlMapping url = repository.findByUserIdAndShortCode(userId,shortCode)
                .orElseThrow(() -> new UrlNotFoundException("Short code not found"));

        if (isExpired(url)) {
            throw new UrlExpiredException("URL expired");
        }

        return toDTO(url);
    }

    private boolean isExpired(UrlMapping url) {
        return url.getExpiresAt() != null &&
                url.getExpiresAt().isBefore(LocalDateTime.now());
    }

    private UrlMappingDTO toDTO(UrlMapping url) {
        return UrlMappingDTO.builder()
                .originalUrl(url.getOriginalUrl())
                .shortCode(url.getShortCode())
                .shortUrl(baseUrl + "/api/v1/redirect/" + url.getShortCode())
                .createdAt(url.getCreatedAt())
                .expiresAt(url.getExpiresAt())
                .clickCount(url.getClickCount())
                .build();
    }

    // ===================== CREATE =====================
    @Override
    @Transactional
    @CachePut(value = "urlCache", key = "#result.shortCode")
    public UrlMappingDTO createShortUrl(String userId, UrlMappingRequest request) {

        String alias = request.getCustomAlias();

        if (alias != null && !alias.isBlank() &&
                repository.existsByShortCode(alias)) {
            throw new AliasAlreadyExistsException("Alias already exists");
        }

        UrlMapping entity = new UrlMapping();
        entity.setUserId(userId);
        entity.setOriginalUrl(request.getOriginalUrl());
        entity.setExpiresAt(
                request.getExpiresAt() != null
                        ? request.getExpiresAt()
                        : LocalDateTime.now().plusDays(30)
        );

        if (alias != null && !alias.isBlank()) {
            entity.setShortCode(alias);
            repository.save(entity);
        } else {
            UrlMapping saved = repository.save(entity);
            String code = Base62Encoder.encode(saved.getId());
            saved.setShortCode(code);
            repository.save(saved);
            entity = saved;
        }

        return toDTO(entity);
    }

    // ===================== DELETE =====================
    @Override
    @Transactional
    @CacheEvict(value = "urlCache", allEntries = true)
    public void deleteUrl(String userId, String shortCode) {

        UrlMapping url = repository.findByUserIdAndShortCode(userId, shortCode)
                .orElseThrow(() -> new UrlNotFoundException("URL not found or not owned by user"));

        repository.delete(url);
    }

    // ===================== LIST =====================
    @Override
    public Page<UrlMappingDTO> getAllUrls(String userId, int page, int size) {
        return repository.findByUserIdOrderByCreatedAtDesc(userId, PageRequest.of(page, size))
                .map(this::toDTO);
    }

    // ===================== STATS =====================
    @Override
    public UrlMappingDTO getStats(String userId, String shortCode) {

        UrlMapping url = repository.findByUserIdAndShortCode(userId, shortCode)
                .orElseThrow(() -> new UrlNotFoundException("URL not found or unauthorized"));

        long buffered = clickCountService.getBufferedCount(shortCode);
        long liveCount = url.getClickCount() + buffered;

        return UrlMappingDTO.builder()
                .originalUrl(url.getOriginalUrl())
                .shortCode(url.getShortCode())
                .shortUrl(baseUrl + "/api/v1/redirect/" + shortCode)
                .createdAt(url.getCreatedAt())
                .expiresAt(url.getExpiresAt())
                .clickCount(liveCount)
                .build();
    }
}