package com.notifyhub.notification.dto;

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
public class DryRunResponse {

    private String renderedSubject;
    private String renderedBody;
    private String senderAddress;
}
