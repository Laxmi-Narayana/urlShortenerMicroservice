package com.lucke.url_shortener.service;

import com.lucke.url_shortener.model.dto.UrlMappingDTO;
import com.lucke.url_shortener.model.request.UrlMappingRequest;
import org.springframework.data.domain.Page;

public interface UrlMappingService {

    UrlMappingDTO getPublicUrl(String shortCode);

    UrlMappingDTO getUserUrl(String userId,String shortCode);

    UrlMappingDTO createShortUrl(String userId, UrlMappingRequest request);

    void deleteUrl(String userId, String shortCode);

    Page<UrlMappingDTO> getAllUrls(String userId, int page, int size);

    UrlMappingDTO getStats(String userId, String shortCode);
}