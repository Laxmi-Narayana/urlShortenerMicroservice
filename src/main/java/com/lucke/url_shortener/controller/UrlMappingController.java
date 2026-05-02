package com.lucke.url_shortener.controller;

import com.lucke.url_shortener.model.dto.AuthUserDTO;
import com.lucke.url_shortener.model.dto.UrlMappingDTO;
import com.lucke.url_shortener.model.request.UrlMappingRequest;
import com.lucke.url_shortener.service.ClickCountService;
import com.lucke.url_shortener.service.UrlMappingService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class UrlMappingController {

    private final UrlMappingService urlMappingService;
    private final ClickCountService clickCountService;

    // 🔓 PUBLIC REDIRECT
    @GetMapping("/redirect/{shortCode}")
    public ResponseEntity<Void> redirect(@PathVariable String shortCode) {

        UrlMappingDTO dto = urlMappingService.getPublicUrl(shortCode);
        clickCountService.increment(shortCode);

        return ResponseEntity.status(HttpStatus.TEMPORARY_REDIRECT)
                .header("Location", dto.getOriginalUrl())
                .build();
    }

    // 🔐 GET SINGLE (PRIVATE)
    @GetMapping("/urls/{shortCode}")
    public ResponseEntity<UrlMappingDTO> getUrl(
            @AuthenticationPrincipal AuthUserDTO user,
            @PathVariable String shortCode) {

        if (user == null) {
            throw new RuntimeException("Unauthorized");
        }

        return ResponseEntity.ok(
                urlMappingService.getUserUrl(user.getUserId(), shortCode)
        );
    }

    // 🔐 CREATE
    @PostMapping("/urls")
    public ResponseEntity<UrlMappingDTO> createShortUrl(
            @AuthenticationPrincipal AuthUserDTO user,
            @Valid @RequestBody UrlMappingRequest request) {

        if (user == null) {
            throw new RuntimeException("Unauthorized");
        }

        UrlMappingDTO response =
                urlMappingService.createShortUrl(user.getUserId(), request);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    // 🔐 LIST
    @GetMapping("/urls")
    public ResponseEntity<Page<UrlMappingDTO>> getAllUrls(
            @AuthenticationPrincipal AuthUserDTO user,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int size) {

        if (user == null) {
            throw new RuntimeException("Unauthorized");
        }

        return ResponseEntity.ok(
                urlMappingService.getAllUrls(user.getUserId(), page, size)
        );
    }

    // 🔐 DELETE
    @DeleteMapping("/urls/{shortCode}")
    public ResponseEntity<Void> deleteUrl(
            @AuthenticationPrincipal AuthUserDTO user,
            @PathVariable String shortCode) {

        if (user == null) {
            throw new RuntimeException("Unauthorized");
        }

        urlMappingService.deleteUrl(user.getUserId(), shortCode);
        return ResponseEntity.noContent().build();
    }

    // 🔐 STATS
    @GetMapping("/urls/{shortCode}/stats")
    public ResponseEntity<UrlMappingDTO> getStats(
            @AuthenticationPrincipal AuthUserDTO user,
            @PathVariable String shortCode) {

        if (user == null) {
            throw new RuntimeException("Unauthorized");
        }

        return ResponseEntity.ok(
                urlMappingService.getStats(user.getUserId(), shortCode)
        );
    }
}