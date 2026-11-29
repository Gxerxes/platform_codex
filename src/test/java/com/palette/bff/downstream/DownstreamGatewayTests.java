package com.palette.bff.downstream;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DownstreamGatewayTests {

    @Test
    void rejectsUnknownServiceBeforeRequest() {
        DownstreamRegistry registry = new DownstreamRegistry(
                new DownstreamProperties(java.util.Map.of()));
        DownstreamGateway gateway = new DownstreamGateway(registry);

        assertThatThrownBy(() -> gateway.get("unknown", "health",
                new org.springframework.http.HttpHeaders(), "test-correlation"))
                .isInstanceOf(UnknownDownstreamException.class);
    }
}
