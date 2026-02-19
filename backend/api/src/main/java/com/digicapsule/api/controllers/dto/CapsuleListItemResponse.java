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
public class CapsuleListItemResponse {

    private UUID id;
    private String title;
    private OffsetDateTime unlockAtUtc;
    private String status;
}
