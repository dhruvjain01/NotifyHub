package com.notifyhub.template.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UpdateTemplateRequest {

    @NotBlank(message = "Subject is required")
    @Size(max = 256, message = "Subject must not exceed 256 characters")
    private String subject;

    @NotBlank(message = "Body is required")
    @Size(max = 65536, message = "Body must not exceed 65536 characters")
    private String body;
}
