package com.palette.bff.observability;

import java.time.Duration;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.springframework.stereotype.Component;

@Component
public class ObservabilityMetrics {

    private final MeterRegistry meterRegistry;

    public ObservabilityMetrics(MeterRegistry meterRegistry) {
        this.meterRegistry = meterRegistry;
    }

    public void recordRequest(String method, String outcome, Duration duration) {
        Timer.builder("palette.http.request.duration")
                .tag("method", method)
                .tag("outcome", outcome)
                .publishPercentileHistogram()
                .register(meterRegistry)
                .record(duration);

        Counter.builder("palette.http.requests.total")
                .tag("method", method)
                .tag("outcome", outcome)
                .register(meterRegistry)
                .increment();
    }

    public void recordDownstreamFailure(String serviceName) {
        Counter.builder("palette.downstream.failures.total")
                .tag("service", serviceName)
                .register(meterRegistry)
                .increment();
    }
}
