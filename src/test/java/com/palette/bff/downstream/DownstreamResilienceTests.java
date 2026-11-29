package com.palette.bff.downstream;

import java.net.URI;
import java.util.Map;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class DownstreamResilienceTests {

    @Test
    void appliesSafeResilienceDefaultsForLegacyConstructor() {
        DownstreamProperties.DownstreamService service =
                new DownstreamProperties.DownstreamService(
                        URI.create("https://mock.example.test"),
                        1000, 2000, false);

        assertThat(service.retryAttempts()).isEqualTo(2);
        assertThat(service.retryBackoffMs()).isEqualTo(100L);
        assertThat(service.circuitFailureThreshold()).isEqualTo(5);
        assertThat(service.circuitOpenSeconds()).isEqualTo(30L);
    }

    @Test
    void normalizesInvalidResilienceValues() {
        DownstreamProperties.DownstreamService service =
                new DownstreamProperties.DownstreamService(
                        URI.create("https://mock.example.test"),
                        0, 0, false, -1, -1L, 0, 0L);

        assertThat(service.connectTimeoutMs()).isEqualTo(3000);
        assertThat(service.readTimeoutMs()).isEqualTo(5000);
        assertThat(service.retryAttempts()).isZero();
        assertThat(service.retryBackoffMs()).isZero();
        assertThat(service.circuitFailureThreshold()).isEqualTo(5);
        assertThat(service.circuitOpenSeconds()).isEqualTo(30L);
    }
}
