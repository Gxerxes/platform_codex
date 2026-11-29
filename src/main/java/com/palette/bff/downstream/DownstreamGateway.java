package com.palette.bff.downstream;

import java.net.SocketTimeoutException;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

@Service
public class DownstreamGateway {

    private final DownstreamRegistry registry;
    private final ConcurrentHashMap<String, CircuitState> circuits = new ConcurrentHashMap<>();

    public DownstreamGateway(DownstreamRegistry registry) {
        this.registry = registry;
    }

    public ResponseEntity<byte[]> get(String serviceName, String path,
                                      HttpHeaders incomingHeaders,
                                      String correlationId) {
        DownstreamProperties.DownstreamService service = registry.find(serviceName)
                .orElseThrow(() -> new UnknownDownstreamException(serviceName));

        CircuitState circuit = circuits.computeIfAbsent(serviceName,
                ignored -> new CircuitState());
        if (circuit.isOpen(service.circuitOpenSeconds())) {
            throw new DownstreamUnavailableException(serviceName,
                    new IllegalStateException("Circuit is open"));
        }

        String safePath = normalizePath(path);
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofMillis(service.connectTimeoutMs()));
        factory.setReadTimeout(Duration.ofMillis(service.readTimeoutMs()));

        RestClient client = RestClient.builder()
                .baseUrl(service.baseUrl().toString())
                .requestFactory(factory)
                .build();

        int attempts = Math.max(1, service.retryAttempts());
        ResourceAccessException lastFailure = null;
        for (int attempt = 1; attempt <= attempts; attempt++) {
            try {
                HttpHeaders outgoingHeaders = controlledHeaders(incomingHeaders, correlationId);
                ResponseEntity<byte[]> response = client.get()
                        .uri("/" + safePath)
                        .headers(headers -> headers.addAll(outgoingHeaders))
                        .exchange((request, httpResponse) -> {
                            byte[] body = httpResponse.getBody().readAllBytes();
                            return ResponseEntity.status(httpResponse.getStatusCode())
                                    .headers(httpResponse.getHeaders())
                                    .body(body);
                        });
                circuit.recordSuccess();
                return response;
            } catch (ResourceAccessException ex) {
                lastFailure = ex;
                circuit.recordFailure();
                if (attempt < attempts) {
                    try {
                        Thread.sleep(service.retryBackoffMs() * attempt);
                    } catch (InterruptedException interrupted) {
                        Thread.currentThread().interrupt();
                        throw new DownstreamUnavailableException(serviceName, interrupted);
                    }
                }
            }
        }

        if (circuit.failureCount() >= service.circuitFailureThreshold()) {
            circuit.open(service.circuitOpenSeconds());
        }
        if (lastFailure != null && (lastFailure.getCause() instanceof SocketTimeoutException
                || lastFailure.getCause() instanceof java.net.SocketTimeoutException)) {
            throw new DownstreamTimeoutException(serviceName, lastFailure);
        }
        throw new DownstreamUnavailableException(serviceName, lastFailure);
    }

    private String normalizePath(String path) {
        if (path == null || path.isBlank()) {
            return "";
        }
        if (path.contains("..") || path.startsWith("/") || path.contains("?")) {
            throw new IllegalArgumentException("Invalid downstream path");
        }
        return path;
    }

    private HttpHeaders controlledHeaders(HttpHeaders incomingHeaders, String correlationId) {
        HttpHeaders headers = new HttpHeaders();
        headers.set("X-Correlation-ID", correlationId);
        headers.setAccept(List.of(MediaType.APPLICATION_JSON));
        for (String name : List.of("Accept", "Content-Type", "If-Match", "If-None-Match")) {
            if (incomingHeaders.getFirst(name) != null) {
                headers.set(name, incomingHeaders.getFirst(name));
            }
        }
        return headers;
    }

    private static final class CircuitState {
        private int failures;
        private Instant openedUntil;

        synchronized boolean isOpen(long openSeconds) {
            if (openedUntil == null) {
                return false;
            }
            if (Instant.now().isBefore(openedUntil)) {
                return true;
            }
            openedUntil = null;
            failures = 0;
            return false;
        }

        synchronized void recordSuccess() {
            failures = 0;
            openedUntil = null;
        }

        synchronized void recordFailure() {
            failures++;
        }

        synchronized int failureCount() {
            return failures;
        }

        synchronized void open(long openSeconds) {
            openedUntil = Instant.now().plusSeconds(openSeconds);
        }
    }
}
