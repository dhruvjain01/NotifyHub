package com.notifyhub.audit;

import com.notifyhub.audit.dto.AuditEvent;

public interface AuditPublisher {

    void publish(AuditEvent event);
}
