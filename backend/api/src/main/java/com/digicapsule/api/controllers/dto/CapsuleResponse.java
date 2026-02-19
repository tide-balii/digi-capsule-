package com.digicapsule.api.controllers.dto;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class CapsuleResponse {

    private UUID id;
    private String title;
    private String bodyText;
    private OffsetDateTime unlockAtUtc;
    private String status;
    private List<AttachmentDto> attachments;
    private OffsetDateTime createdAt;
    private OffsetDateTime updatedAt;
}
