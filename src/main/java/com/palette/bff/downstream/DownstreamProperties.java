package com.palette.bff.downstream;

import java.net.URI;
import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "palette.downstream")
public record DownstreamProperties(
        Map<String, DownstreamService> services
) {
    public DownstreamProperties {
        services = services == null ? new LinkedHashMap<>() : new LinkedHashMap<>(services);
    }

    public record DownstreamService(
            URI baseUrl,
            int connectTimeoutMs,
            int readTimeoutMs,
            boolean allowPrivateAddress,
            int retryAttempts,
            long retryBackoffMs,
            int circuitFailureThreshold,
            long circuitOpenSeconds
    ) {
        public DownstreamService(URI baseUrl, int connectTimeoutMs, int readTimeoutMs,
                                 boolean allowPrivateAddress) {
            this(baseUrl, connectTimeoutMs, readTimeoutMs, allowPrivateAddress,
                    2, 100L, 5, 30L);
        }

        public DownstreamService {
            if (connectTimeoutMs <= 0) connectTimeoutMs = 3000;
            if (readTimeoutMs <= 0) readTimeoutMs = 5000;
            if (retryAttempts < 0) retryAttempts = 0;
            if (retryBackoffMs < 0) retryBackoffMs = 0;
            if (circuitFailureThreshold <= 0) circuitFailureThreshold = 5;
            if (circuitOpenSeconds <= 0) circuitOpenSeconds = 30;
        }
    }
}
