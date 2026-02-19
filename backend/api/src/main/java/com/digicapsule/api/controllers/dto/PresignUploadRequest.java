package com.digicapsule.api.controllers.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class PresignUploadRequest {

    @NotBlank(message = "Filename is required")
    private String filename;

    @NotBlank(message = "MIME type is required")
    @Pattern(regexp = "^(image/png|image/jpeg|application/pdf|text/plain)$", message = "Allowed MIME types: image/png, image/jpeg, application/pdf, text/plain")
    private String mimeType;

    @NotNull(message = "Size in bytes is required")
    @Max(value = 10 * 1024 * 1024, message = "Max file size is 10MB")
    private Long sizeBytes;
}
