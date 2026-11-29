package com.palette.bff.downstream;

public class DownstreamTimeoutException extends RuntimeException {
    public DownstreamTimeoutException(String serviceName, Throwable cause) {
        super("Downstream timeout: " + serviceName, cause);
    }
}
