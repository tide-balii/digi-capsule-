package com.digicapsule.api.controllers.dto;

import java.time.OffsetDateTime;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class PresignUploadResponse {
    private UUID attachmentId;
    private String storageKey;
    private String uploadUrl;
    private OffsetDateTime expiresAtUtc;
}
