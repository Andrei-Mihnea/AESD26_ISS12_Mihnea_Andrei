package com.example.optimizationworker.infrastructure.http;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("optimization.worker.distance-resilience")
public record DistanceResilienceProperties(
        boolean enabled,
        Duration connectTimeout,
        Duration readTimeout,
        int retryAttempts,
        Duration retryDelay,
        int circuitWindowSize,
        float circuitFailureRate,
        Duration circuitOpenDuration,
        int circuitHalfOpenCalls,
        int bulkheadMaxConcurrentCalls,
        int rateLimit,
        Duration rateLimitPeriod) {}
