package com.palette.bff.downstream;

import java.net.URI;
import java.util.Map;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DownstreamRegistryTests {

    @Test
    void findsRegisteredService() {
        DownstreamProperties properties = new DownstreamProperties(Map.of(
                "mock", new DownstreamProperties.DownstreamService(
                        URI.create("https://mock.example.test"), 1000, 2000, false)
        ));

        DownstreamRegistry registry = new DownstreamRegistry(properties);

        assertThat(registry.find("mock")).isPresent();
        assertThat(registry.find("../../secret")).isEmpty();
    }

    @Test
    void rejectsPrivateAddressWhenNotExplicitlyAllowed() {
        DownstreamProperties properties = new DownstreamProperties(Map.of(
                "mock", new DownstreamProperties.DownstreamService(
                        URI.create("http://127.0.0.1:18080"), 1000, 2000, false)
        ));

        assertThatThrownBy(() -> new DownstreamRegistry(properties))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
