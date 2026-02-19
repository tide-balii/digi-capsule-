package com.digicapsule.api.controllers.dto;

import java.time.OffsetDateTime;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

@Data
@SuperBuilder
@AllArgsConstructor
@NoArgsConstructor
public abstract class AttachmentDto {
    private UUID id;
    private String originalFilename;
    private String mimeType;
    private Long sizeBytes;
    private OffsetDateTime createdAt;
}
