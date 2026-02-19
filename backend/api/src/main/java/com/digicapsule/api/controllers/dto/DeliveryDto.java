package com.digicapsule.api.controllers.dto;

import java.time.OffsetDateTime;
import java.util.UUID;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class DeliveryDto {
    private UUID id;
    private String recipientEmail;
    private OffsetDateTime expiresAtUtc;
    private OffsetDateTime createdAt;
    private OffsetDateTime usedAt;
    private OffsetDateTime revokedAtUtc;
}
