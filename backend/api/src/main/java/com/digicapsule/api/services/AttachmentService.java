package com.digicapsule.api.services;

import com.digicapsule.api.controllers.dto.PresignUploadRequest;
import com.digicapsule.api.controllers.dto.PresignUploadResponse;
import com.digicapsule.api.domain.Attachment;
import com.digicapsule.api.domain.Capsule;
import com.digicapsule.api.domain.User;
import com.digicapsule.api.repositories.AttachmentRepository;
import com.digicapsule.api.repositories.CapsuleRepository;
import com.digicapsule.api.repositories.UserRepository;
import java.time.OffsetDateTime;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AttachmentService {

    private final AttachmentRepository attachmentRepository;
    private final CapsuleRepository capsuleRepository;
    private final UserRepository userRepository;
    private final StorageService storageService;

    @Transactional
    public PresignUploadResponse presignUpload(String userEmail, UUID capsuleId, PresignUploadRequest request) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        Capsule capsule = capsuleRepository.findByIdAndUserId(capsuleId, user.getId())
                .orElseThrow(() -> new RuntimeException("Capsule not found"));

        // Generate a unique storage key: capsules/{capsuleId}/{uuid}_{filename}
        String storageKey = String.format("capsules/%s/%s_%s",
                capsuleId, UUID.randomUUID(), request.getFilename().replaceAll("\\s+", "_"));

        String uploadUrl = storageService.generatePresignedUploadUrl(storageKey, request.getMimeType());

        Attachment attachment = Attachment.builder()
                .capsule(capsule)
                .storageKey(storageKey)
                .originalFilename(request.getFilename())
                .mimeType(request.getMimeType())
                .sizeBytes(request.getSizeBytes())
                .build();

        Attachment saved = attachmentRepository.save(attachment);

        return PresignUploadResponse.builder()
                .attachmentId(saved.getId())
                .storageKey(storageKey)
                .uploadUrl(uploadUrl)
                .expiresAtUtc(OffsetDateTime.now().plusMinutes(10))
                .build();
    }
}
