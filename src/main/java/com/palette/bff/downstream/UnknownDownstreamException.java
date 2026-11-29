package com.palette.bff.downstream;

public class UnknownDownstreamException extends RuntimeException {
    public UnknownDownstreamException(String serviceName) {
        super("Unknown downstream service: " + serviceName);
    }
}
