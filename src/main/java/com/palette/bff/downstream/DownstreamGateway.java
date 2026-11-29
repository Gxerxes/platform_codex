package com.palette.bff.downstream;

import java.net.SocketTimeoutException;
import java.time.Duration;
import java.util.List;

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

    public DownstreamGateway(DownstreamRegistry registry) {
        this.registry = registry;
    }

    public ResponseEntity<byte[]> get(String serviceName, String path,
                                      HttpHeaders incomingHeaders,
                                      String correlationId) {
        DownstreamProperties.DownstreamService service = registry.find(serviceName)
                .orElseThrow(() -> new UnknownDownstreamException(serviceName));

        String safePath = normalizePath(path);
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofMillis(service.connectTimeoutMs()));
        factory.setReadTimeout(Duration.ofMillis(service.readTimeoutMs()));

        RestClient client = RestClient.builder()
                .baseUrl(service.baseUrl().toString())
                .requestFactory(factory)
                .build();

        try {
            HttpHeaders outgoingHeaders = controlledHeaders(incomingHeaders, correlationId);
            return client.get()
                    .uri("/" + safePath)
                    .headers(headers -> headers.addAll(outgoingHeaders))
                    .exchange((request, response) -> {
                        byte[] body = response.getBody().readAllBytes();
                        return ResponseEntity.status(response.getStatusCode())
                                .headers(response.getHeaders())
                                .body(body);
                    });
        } catch (ResourceAccessException ex) {
            if (ex.getCause() instanceof SocketTimeoutException
                    || ex.getCause() instanceof java.net.SocketTimeoutException) {
                throw new DownstreamTimeoutException(serviceName, ex);
            }
            throw new DownstreamUnavailableException(serviceName, ex);
        }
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
}
