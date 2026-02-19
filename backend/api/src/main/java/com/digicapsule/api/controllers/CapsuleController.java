package com.digicapsule.api.controllers;

import com.digicapsule.api.controllers.dto.CapsuleListItemResponse;
import com.digicapsule.api.controllers.dto.CapsuleResponse;
import com.digicapsule.api.controllers.dto.CreateCapsuleRequest;
import com.digicapsule.api.controllers.dto.CreateUnlockLinkRequest;
import com.digicapsule.api.controllers.dto.CreateUnlockLinkResponse;
import com.digicapsule.api.controllers.dto.DeliveryDto;
import com.digicapsule.api.controllers.dto.DownloadUrlResponse;
import com.digicapsule.api.controllers.dto.RevokeLinkRequest;
import com.digicapsule.api.services.CapsuleService;
import jakarta.validation.Valid;
import java.security.Principal;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/capsules")
@RequiredArgsConstructor
public class CapsuleController {

    private final CapsuleService capsuleService;
    private final com.digicapsule.api.services.DeliveryService deliveryService;

    @PostMapping
    public ResponseEntity<CapsuleResponse> createCapsule(
            Principal principal,
            @RequestBody @Valid CreateCapsuleRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(capsuleService.createCapsule(principal.getName(), request));
    }

    @PostMapping("/{capsuleId}/unlock-link")
    public ResponseEntity<CreateUnlockLinkResponse> createUnlockLink(
            @PathVariable UUID capsuleId,
            @Valid @RequestBody CreateUnlockLinkRequest request,
            Principal principal) {

        return ResponseEntity.ok(deliveryService.createUnlockLink(
                principal.getName(),
                capsuleId,
                request.getRecipientEmail(),
                request.getTtlHours()));
    }

    @GetMapping("/{capsuleId}/unlock-links")
    public ResponseEntity<List<DeliveryDto>> listUnlockLinks(
            @PathVariable UUID capsuleId,
            Principal principal) {
        return ResponseEntity.ok(deliveryService.getLinksForCapsule(principal.getName(), capsuleId));
    }

    @PostMapping("/{capsuleId}/unlock-links/{deliveryId}/revoke")
    public ResponseEntity<Void> revokeUnlockLink(
            @PathVariable UUID capsuleId,
            @PathVariable UUID deliveryId,
            @RequestBody(required = false) RevokeLinkRequest request,
            Principal principal) {
        String reason = (request != null) ? request.getReason() : null;
        if (reason != null && reason.length() > 200) {
            reason = reason.substring(0, 200);
        }

        deliveryService.revokeLink(principal.getName(), capsuleId, deliveryId, reason);
        return ResponseEntity.ok().build();
    }

    @GetMapping
    public ResponseEntity<Page<CapsuleListItemResponse>> listCapsules(
            Principal principal,
            Pageable pageable) {
        return ResponseEntity.ok(capsuleService.listCapsules(principal.getName(), pageable));
    }

    @GetMapping("/{id}")
    public ResponseEntity<CapsuleResponse> getCapsule(
            Principal principal,
            @PathVariable UUID id) {
        return ResponseEntity.ok(capsuleService.getCapsule(principal.getName(), id));
    }

    @GetMapping("/{id}/attachments/{attachmentId}/download-url")
    public ResponseEntity<DownloadUrlResponse> getAttachmentDownloadUrl(
            Principal principal,
            @PathVariable UUID id,
            @PathVariable UUID attachmentId) {
        DownloadUrlResponse response = capsuleService.getAttachmentDownloadUrl(principal.getName(), id, attachmentId);
        return ResponseEntity.ok()
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .body(response);
    }
}
