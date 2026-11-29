package com.palette.bff.observability;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class AuditLogger {

    private static final Logger log = LoggerFactory.getLogger("com.palette.bff.audit");

    public void record(String event, String subject, boolean success) {
        log.info("audit event={} subject={} success={} correlationId={}",
                event,
                subject == null ? "anonymous" : subject,
                success,
                org.slf4j.MDC.get(CorrelationIdFilter.MDC_KEY));
    }
}
