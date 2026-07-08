package com.notifyhub.template.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TemplateResponse {

    private UUID id;
    private String name;
    private String subject;
    private String body;
    private Integer version;
    private Boolean active;
    private Instant createdAt;
    private Instant updatedAt;
}
