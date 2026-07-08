package com.notifyhub.application.dto;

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
public class RegisterApplicationRequest {

    @NotBlank(message = "Application name is required")
    @Size(max = 128, message = "Application name must not exceed 128 characters")
    private String name;

    private String description;

    @Size(max = 255, message = "Default sender must not exceed 255 characters")
    private String defaultSender;
}
