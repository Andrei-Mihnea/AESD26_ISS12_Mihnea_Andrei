package com.example.optimizationworker.infrastructure.http;

public class DistanceServiceUnavailableException extends RuntimeException {
    public DistanceServiceUnavailableException(Throwable cause) {
        super("Distance service is unavailable", cause);
    }
}
