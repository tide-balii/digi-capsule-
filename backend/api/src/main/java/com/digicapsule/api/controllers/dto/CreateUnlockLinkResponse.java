package com.digicapsule.api.controllers.dto;

import java.time.OffsetDateTime;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class CreateUnlockLinkResponse {
    private String url;
    private String token;
    private OffsetDateTime expiresAtUtc;
}
