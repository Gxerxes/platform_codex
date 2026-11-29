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
            boolean allowPrivateAddress
    ) {
        public DownstreamService {
            if (connectTimeoutMs <= 0) {
                connectTimeoutMs = 3000;
            }
            if (readTimeoutMs <= 0) {
                readTimeoutMs = 5000;
            }
        }
    }
}
