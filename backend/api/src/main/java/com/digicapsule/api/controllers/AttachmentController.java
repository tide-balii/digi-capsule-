package com.digicapsule.api.controllers;

import com.digicapsule.api.controllers.dto.PresignUploadRequest;
import com.digicapsule.api.controllers.dto.PresignUploadResponse;
import com.digicapsule.api.services.AttachmentService;
import jakarta.validation.Valid;
import java.security.Principal;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/capsules/{capsuleId}/attachments")
@RequiredArgsConstructor
public class AttachmentController {

    private final AttachmentService attachmentService;

    @PostMapping("/presign-upload")
    public ResponseEntity<PresignUploadResponse> presignUpload(
            @PathVariable UUID capsuleId,
            @RequestBody @Valid PresignUploadRequest request,
            Principal principal) {

        return ResponseEntity.ok(attachmentService.presignUpload(principal.getName(), capsuleId, request));
    }
}
