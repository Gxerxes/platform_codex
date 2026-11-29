package com.palette.bff.observability;

import java.time.Duration;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ObservabilityMetricsTests {

    @Test
    void recordsRequestAndDownstreamMetrics() {
        SimpleMeterRegistry registry = new SimpleMeterRegistry();
        ObservabilityMetrics metrics = new ObservabilityMetrics(registry);

        metrics.recordRequest("GET", "success", Duration.ofMillis(25));
        metrics.recordDownstreamFailure("mock-service");

        assertThat(registry.find("palette.http.requests.total").counter()).isNotNull();
        assertThat(registry.find("palette.http.request.duration").timer()).isNotNull();
        assertThat(registry.find("palette.downstream.failures.total").counter()).isNotNull();
    }
}
