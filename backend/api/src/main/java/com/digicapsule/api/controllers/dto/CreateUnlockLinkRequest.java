package com.digicapsule.api.controllers.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.Data;

@Data
@lombok.Builder
@lombok.AllArgsConstructor
@lombok.NoArgsConstructor
public class CreateUnlockLinkRequest {
    @Email
    private String recipientEmail;

    @Min(1)
    @Max(168) // 7 days
    private Integer ttlHours;
}
