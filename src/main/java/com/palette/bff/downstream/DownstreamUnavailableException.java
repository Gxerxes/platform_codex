package com.palette.bff.downstream;

public class DownstreamUnavailableException extends RuntimeException {
    public DownstreamUnavailableException(String serviceName, Throwable cause) {
        super("Downstream unavailable: " + serviceName, cause);
    }
}
