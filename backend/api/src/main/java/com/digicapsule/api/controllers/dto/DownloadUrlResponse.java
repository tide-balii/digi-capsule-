package com.digicapsule.api.controllers.dto;

import java.time.OffsetDateTime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class DownloadUrlResponse {
    private String downloadUrl;
    private OffsetDateTime expiresAtUtc;
}
