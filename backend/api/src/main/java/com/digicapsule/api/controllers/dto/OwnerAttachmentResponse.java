package com.digicapsule.api.controllers.dto;

import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

@Data
@SuperBuilder
@NoArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class OwnerAttachmentResponse extends AttachmentDto {
    // Owner specific fields can go here, currently identical to base but type-safe
}
