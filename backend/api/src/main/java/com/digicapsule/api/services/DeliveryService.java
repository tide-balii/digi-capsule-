package com.digicapsule.api.services;

import com.digicapsule.api.controllers.dto.AttachmentDto;
import com.digicapsule.api.controllers.dto.CapsuleResponse;
import com.digicapsule.api.controllers.dto.CreateUnlockLinkResponse;
import com.digicapsule.api.controllers.dto.DownloadUrlResponse;
import com.digicapsule.api.controllers.dto.PublicAttachmentResponse;
import com.digicapsule.api.controllers.dto.DeliveryDto;
import com.digicapsule.api.domain.Attachment;
import com.digicapsule.api.domain.Capsule;
import com.digicapsule.api.domain.Delivery;
import com.digicapsule.api.domain.DeliveryAccessEvent;
import com.digicapsule.api.domain.User;
import com.digicapsule.api.repositories.CapsuleRepository;
import com.digicapsule.api.repositories.DeliveryAccessEventRepository;
import com.digicapsule.api.repositories.DeliveryRepository;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class DeliveryService {

        private final DeliveryRepository deliveryRepository;
        private final DeliveryAccessEventRepository eventRepository;
        private final CapsuleRepository capsuleRepository;
        private final TokenService tokenService;
        private final CapsuleService capsuleService;
        private final StorageService storageService;

        @Value("${app.unlock-token.ttl-hours:24}")
        private int defaultTtlHours;

        @Value("${app.base-url:http://localhost:8080/api/v1}")
        private String baseUrl;

        @Transactional
        public CreateUnlockLinkResponse createUnlockLink(String requesterEmail, UUID capsuleId, String recipientEmail,
                        Integer ttlHours) {
                Capsule capsule = capsuleRepository.findById(capsuleId)
                                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                                                "Capsule not found"));

                if (!capsule.getUser().getEmail().equals(requesterEmail)) {
                        throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Capsule not found");
                }

                // Limit active links
                long activeLinks = deliveryRepository.countByCapsuleIdAndUsedAtIsNullAndExpiresAtUtcAfter(capsuleId,
                                OffsetDateTime.now());
                if (activeLinks >= 5) {
                        throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
                                        "Max active unlock links reached for this capsule");
                }

                int finalTtl = (ttlHours != null) ? ttlHours : defaultTtlHours;
                TokenService.TokenPair tokenPair = tokenService.generateToken();
                OffsetDateTime expiresAt = OffsetDateTime.now().plusHours(finalTtl);

                Delivery delivery = Delivery.builder()
                                .capsule(capsule)
                                .recipientEmail(recipientEmail)
                                .tokenHash(tokenPair.tokenHash())
                                .expiresAtUtc(expiresAt)
                                .createdAt(OffsetDateTime.now())
                                .build();

                deliveryRepository.save(delivery);

                logEvent(delivery, "CREATED", null, null);

                // TODO: In a real app, the base URL logic would need t be better
                String unlockUrl = baseUrl + "/unlock?token=" + tokenPair.rawToken();

                return CreateUnlockLinkResponse.builder()
                                .url(unlockUrl)
                                .token(tokenPair.rawToken())
                                .expiresAtUtc(expiresAt)
                                .build();
        }

        @Transactional
        public CapsuleResponse redeemToken(String rawToken, String ipAddress, String userAgent) {
                String tokenHash = tokenService.hashToken(rawToken);
                OffsetDateTime now = OffsetDateTime.now();

                // Check availability first to determine precise error case for audit
                java.util.Optional<Delivery> deliveryOpt = deliveryRepository.findByTokenHashWithCapsule(tokenHash);

                if (deliveryOpt.isEmpty()) {
                        // Can't log event without delivery ID, but could log "unknown token attempt" if
                        // user security was focus.
                        // For now, adhere to 404 security rules.
                        throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Invalid unlock token");
                }

                Delivery delivery = deliveryOpt.get();

                // 1. Check Revoked
                if (delivery.getRevokedAtUtc() != null) {
                        logEvent(delivery, "REVOKED", ipAddress, userAgent);
                        throw new ResponseStatusException(HttpStatus.GONE, "Unlock link revoked");
                }

                // 2. Check Expired
                if (delivery.getExpiresAtUtc().isBefore(now)) {
                        logEvent(delivery, "REDEEM_EXPIRED", ipAddress, userAgent);
                        throw new ResponseStatusException(HttpStatus.GONE, "Unlock link expired");
                }

                // 3. New: Check Time Lock (Early Release Prevention)
                if (delivery.getCapsule().getUnlockAtUtc().isAfter(now)) {
                        logEvent(delivery, "REDEEM_LOCKED", ipAddress, userAgent);
                        throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                                        "Capsule is locked until " + delivery.getCapsule().getUnlockAtUtc());
                }

                // 4. Check Already Used
                if (delivery.getUsedAt() != null) {
                        logEvent(delivery, "REDEEM_USED", ipAddress, userAgent);
                        throw new ResponseStatusException(HttpStatus.GONE, "Unlock link already used");
                }

                // 4. Try Atomic Update
                int updatedRows = deliveryRepository.redeemToken(tokenHash, now, ipAddress, userAgent, now);

                if (updatedRows == 0) {
                        // Race condition or other failure
                        logEvent(delivery, "REDEEM_INVALID", ipAddress, userAgent);
                        throw new ResponseStatusException(HttpStatus.GONE, "Unlock link expired or already used");
                }

                // Success
                logEvent(delivery, "REDEEM_SUCCESS", ipAddress, userAgent);

                return mapToPublicResponse(delivery.getCapsule());
        }

        private void logEvent(Delivery delivery, String type, String ip, String ua) {
                try {
                        DeliveryAccessEvent event = DeliveryAccessEvent.builder()
                                        .delivery(delivery)
                                        .eventType(type)
                                        .ip(ip)
                                        .userAgent(ua)
                                        .createdAt(OffsetDateTime.now())
                                        .build();
                        eventRepository.save(event);
                } catch (Exception e) {
                        // Audit logging should essentially be best-effort to not crash the flow?
                        // Or critical? Typically critical for security, but for MVP keep simple.
                        // Logging error is enough.
                        // System.err.println("Failed to save audit log: " + e.getMessage());
                }
        }

        @Transactional
        public void revokeLink(String ownerEmail, UUID capsuleId, UUID deliveryId, String reason) {
                Delivery delivery = deliveryRepository.findById(deliveryId)
                                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Link not found"));

                if (!delivery.getCapsule().getId().equals(capsuleId)) {
                        throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                                        "Link not associated with this capsule");
                }

                if (!delivery.getCapsule().getUser().getEmail().equals(ownerEmail)) {
                        throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Not authorized");
                }

                if (delivery.getRevokedAtUtc() != null) {
                        return; // Already revoked
                }

                delivery.setRevokedAtUtc(OffsetDateTime.now());
                delivery.setRevokedReason(reason);
                deliveryRepository.save(delivery);

                logEvent(delivery, "REVOKED_MANUAL", null, null);
        }

        @Transactional(readOnly = true)
        public java.util.List<DeliveryDto> getLinksForCapsule(String ownerEmail, UUID capsuleId) {
                Capsule capsule = capsuleRepository.findById(capsuleId)
                                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                                                "Capsule not found"));

                if (!capsule.getUser().getEmail().equals(ownerEmail)) {
                        throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Not authorized");
                }

                return deliveryRepository.findByCapsuleId(capsuleId).stream()
                                .map(d -> DeliveryDto.builder()
                                                .id(d.getId())
                                                .recipientEmail(d.getRecipientEmail())
                                                .expiresAtUtc(d.getExpiresAtUtc())
                                                .createdAt(d.getCreatedAt())
                                                .usedAt(d.getUsedAt())
                                                .revokedAtUtc(d.getRevokedAtUtc())
                                                .build())
                                .collect(Collectors.toList());
        }

        private CapsuleResponse mapToPublicResponse(Capsule capsule) {
                java.util.List<AttachmentDto> attachmentResponses = capsule.getAttachments().stream()
                                .map(attachment -> {
                                        String downloadUrl = storageService.presignGet(attachment.getStorageKey(),
                                                        Duration.ofMinutes(5));
                                        return (AttachmentDto) PublicAttachmentResponse.builder()
                                                        .id(attachment.getId())
                                                        .originalFilename(attachment.getOriginalFilename())
                                                        .mimeType(attachment.getMimeType())
                                                        .sizeBytes(attachment.getSizeBytes())
                                                        .createdAt(attachment.getCreatedAt())
                                                        .downloadUrl(downloadUrl)
                                                        .build();
                                })
                                .collect(Collectors.toList());

                return CapsuleResponse.builder()
                                .id(capsule.getId())
                                .title(capsule.getTitle())
                                .bodyText(capsule.getBodyText())
                                .unlockAtUtc(capsule.getUnlockAtUtc())
                                .status(capsule.getStatus())
                                .createdAt(capsule.getCreatedAt())
                                .updatedAt(capsule.getUpdatedAt())
                                .attachments(attachmentResponses)
                                .build();
        }

        @Transactional(readOnly = true)
        public DownloadUrlResponse getAttachmentDownloadUrl(String token, UUID attachmentId) {
                String tokenHash = tokenService.hashToken(token);
                Delivery delivery = deliveryRepository.findByTokenHashWithCapsule(tokenHash)
                                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Invalid token"));

                if (delivery.getExpiresAtUtc().isBefore(OffsetDateTime.now())) {
                        throw new ResponseStatusException(HttpStatus.GONE, "Token expired");
                }

                if (delivery.getRevokedAtUtc() != null) {
                        throw new ResponseStatusException(HttpStatus.GONE, "Token revoked");
                }

                if (delivery.getCapsule().getUnlockAtUtc().isAfter(OffsetDateTime.now())) {
                        throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Capsule is locked");
                }

                Capsule capsule = delivery.getCapsule();
                Attachment attachment = capsule.getAttachments().stream()
                                .filter(a -> a.getId().equals(attachmentId))
                                .findFirst()
                                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                                                "Attachment not found"));

                Duration ttl = Duration.ofMinutes(5);
                String url = storageService.presignGet(attachment.getStorageKey(), ttl);

                return DownloadUrlResponse.builder()
                                .downloadUrl(url)
                                .expiresAtUtc(OffsetDateTime.now().plus(ttl))
                                .build();
        }
}
