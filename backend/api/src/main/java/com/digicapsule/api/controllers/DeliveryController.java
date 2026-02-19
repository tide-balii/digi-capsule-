package com.digicapsule.api.controllers;

import com.digicapsule.api.controllers.dto.CapsuleResponse;
import com.digicapsule.api.controllers.dto.DownloadUrlResponse;
import com.digicapsule.api.services.DeliveryService;
import com.digicapsule.api.services.RateLimitService;
import jakarta.servlet.http.HttpServletRequest;
import java.time.Duration;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class DeliveryController {

    private final DeliveryService deliveryService;
    private final RateLimitService rateLimitService;

    @GetMapping("/unlock")
    public ResponseEntity<CapsuleResponse> unlockCapsule(
            @RequestParam String token,
            HttpServletRequest request) {

        String ipAddress = request.getRemoteAddr();

        if (!rateLimitService.tryConsume(ipAddress, "unlock", 30, Duration.ofMinutes(10))) {
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS).build();
        }

        String userAgent = request.getHeader("User-Agent");

        return ResponseEntity.ok(deliveryService.redeemToken(token, ipAddress, userAgent));
    }

    @GetMapping("/unlock/attachments/{attachmentId}/download-url")
    public ResponseEntity<DownloadUrlResponse> getPublicAttachmentDownloadUrl(
            @RequestParam String token,
            @PathVariable UUID attachmentId,
            HttpServletRequest request) {

        String ipAddress = request.getRemoteAddr();

        if (!rateLimitService.tryConsume(ipAddress, "unlock_download", 30, Duration.ofMinutes(10))) {
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS).build();
        }

        DownloadUrlResponse response = deliveryService.getAttachmentDownloadUrl(token, attachmentId);
        return ResponseEntity.ok()
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .header("Referrer-Policy", "no-referrer")
                .body(response);
    }
}
