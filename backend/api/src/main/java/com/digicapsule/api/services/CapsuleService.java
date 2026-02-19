package com.digicapsule.api.services;

import com.digicapsule.api.controllers.dto.AttachmentDto;
import com.digicapsule.api.controllers.dto.OwnerAttachmentResponse;
import com.digicapsule.api.controllers.dto.CapsuleListItemResponse;
import com.digicapsule.api.controllers.dto.CapsuleResponse;
import com.digicapsule.api.controllers.dto.CreateCapsuleRequest;
import com.digicapsule.api.domain.Capsule;
import com.digicapsule.api.controllers.dto.DownloadUrlResponse;
import com.digicapsule.api.domain.Attachment;
import com.digicapsule.api.domain.Capsule;
import com.digicapsule.api.domain.User;
import com.digicapsule.api.repositories.CapsuleRepository;
import com.digicapsule.api.repositories.UserRepository;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class CapsuleService {

        private final CapsuleRepository capsuleRepository;
        private final UserRepository userRepository;
        private final StorageService storageService;
        private final com.digicapsule.api.repositories.DeliveryRepository deliveryRepository;
        private final com.digicapsule.api.services.TokenService tokenService;

        @Transactional
        public CapsuleResponse createCapsule(String fUserEmail, CreateCapsuleRequest request) {
                User user = userRepository.findByEmail(fUserEmail)
                                .orElseThrow(() -> new IllegalArgumentException("User not found"));

                if (request.getUnlockAtUtc().isBefore(OffsetDateTime.now())) {
                        throw new IllegalArgumentException("Unlock time must be in the future");
                }

                Capsule capsule = Capsule.builder()
                                .user(user)
                                .title(request.getTitle())
                                .bodyText(request.getBodyText())
                                .unlockAtUtc(request.getUnlockAtUtc())
                                .build();

                Capsule saved = capsuleRepository.save(capsule);

                // Create Self-Delivery for Owner (so they get an email)
                try {
                        com.digicapsule.api.services.TokenService.TokenPair tokenPair = tokenService.generateToken();
                        // Expiration for owner link? Maybe matches capsule? Or 24h from unlock?
                        // Let's set it to long duration or standard.
                        // Actually, owner doesn't strictly need a magic link if they can login,
                        // but consistency helps.

                        com.digicapsule.api.domain.Delivery ownerDelivery = com.digicapsule.api.domain.Delivery
                                        .builder()
                                        .capsule(saved)
                                        .recipientEmail(user.getEmail())
                                        .tokenHash(tokenPair.tokenHash())
                                        .expiresAtUtc(request.getUnlockAtUtc().plusDays(7)) // 1 week validity
                                        .createdAt(OffsetDateTime.now())
                                        .build();

                        deliveryRepository.save(ownerDelivery);
                        System.out.println("INFO: Created self-delivery for owner: " + user.getEmail());
                } catch (Exception e) {
                        System.err.println("WARN: Failed to create self-delivery for owner: " + e.getMessage());
                }

                return mapToResponse(saved);
        }

        @Transactional(readOnly = true)
        public Page<CapsuleListItemResponse> listCapsules(String userEmail, Pageable pageable) {
                User user = userRepository.findByEmail(userEmail)
                                .orElseThrow(() -> new IllegalArgumentException("User not found"));

                return capsuleRepository.findByUserIdOrderByUnlockAtUtcAsc(user.getId(), pageable)
                                .map(this::mapToListItemResponse);
        }

        @Transactional(readOnly = true)
        public CapsuleResponse getCapsule(String userEmail, UUID capsuleId) {
                User user = userRepository.findByEmail(userEmail)
                                .orElseThrow(() -> new IllegalArgumentException("User not found"));

                Capsule capsule = capsuleRepository.findByIdAndUserId(capsuleId, user.getId())
                                .orElseThrow(() -> new RuntimeException("Capsule not found")); // Using RuntimeException
                                                                                               // maps to 500 by
                                                                                               // default, Controller
                                                                                               // advice needed or
                                                                                               // specific exception.
                // Ideally we should throw a custom ResourceNotFoundException.
                // For simplicity, we'll let Controller handle generic exceptions or use
                // ResponseStatusException in Controller but service shouldn't know HTTP.
                // Let's rely on standard Spring behavior or add simple exception handling.
                // Actually, let's catch standard matching in Controller or throw a specific
                // 'NotFound' type here.

                // Check if locked
                if (capsule.getUnlockAtUtc().isAfter(OffsetDateTime.now())) {
                        // Return redacted version for owner
                        return CapsuleResponse.builder()
                                        .id(capsule.getId())
                                        .title(capsule.getTitle())
                                        .bodyText("[LOCKED] Content is hidden until " + capsule.getUnlockAtUtc())
                                        .unlockAtUtc(capsule.getUnlockAtUtc())
                                        .status(capsule.getStatus())
                                        .createdAt(capsule.getCreatedAt())
                                        .updatedAt(capsule.getUpdatedAt())
                                        .attachments(java.util.Collections.emptyList()) // Hide attachments
                                        .build();
                }

                return mapToResponse(capsule);
        }

        @Transactional(readOnly = true)
        public DownloadUrlResponse getAttachmentDownloadUrl(String userEmail, UUID capsuleId, UUID attachmentId) {
                User user = userRepository.findByEmail(userEmail)
                                .orElseThrow(() -> new IllegalArgumentException("User not found"));

                Capsule capsule = capsuleRepository.findByIdAndUserId(capsuleId, user.getId())
                                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                                                "Capsule not found"));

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

        public CapsuleResponse mapToResponse(Capsule capsule) {
                java.util.List<Attachment> attachments = capsule.getAttachments();
                if (attachments == null) {
                        attachments = java.util.Collections.emptyList();
                }

                java.util.List<AttachmentDto> attachmentResponses = attachments.stream()
                                .map(attachment -> (AttachmentDto) OwnerAttachmentResponse.builder()
                                                .id(attachment.getId())
                                                .originalFilename(attachment.getOriginalFilename())
                                                .mimeType(attachment.getMimeType())
                                                .sizeBytes(attachment.getSizeBytes())
                                                .createdAt(attachment.getCreatedAt())
                                                .build())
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

        private CapsuleListItemResponse mapToListItemResponse(Capsule capsule) {
                return CapsuleListItemResponse.builder()
                                .id(capsule.getId())
                                .title(capsule.getTitle())
                                .unlockAtUtc(capsule.getUnlockAtUtc())
                                .status(capsule.getStatus())
                                .build();
        }
}
