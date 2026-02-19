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
public class AttachmentResponse {
    private UUID id;
    private String storageKey;
    private String originalFilename;
    private String mimeType;
    private Long sizeBytes;
    private OffsetDateTime createdAt;
}
