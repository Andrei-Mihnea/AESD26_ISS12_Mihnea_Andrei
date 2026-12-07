package com.example.optimizationworker.infrastructure.http;

import io.github.resilience4j.bulkhead.Bulkhead;
import io.github.resilience4j.bulkhead.BulkheadConfig;
import io.github.resilience4j.bulkhead.BulkheadFullException;
import io.github.resilience4j.bulkhead.BulkheadRegistry;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import io.github.resilience4j.micrometer.tagged.TaggedBulkheadMetrics;
import io.github.resilience4j.micrometer.tagged.TaggedCircuitBreakerMetrics;
import io.github.resilience4j.micrometer.tagged.TaggedRateLimiterMetrics;
import io.github.resilience4j.micrometer.tagged.TaggedRetryMetrics;
import io.github.resilience4j.ratelimiter.RateLimiter;
import io.github.resilience4j.ratelimiter.RateLimiterConfig;
import io.github.resilience4j.ratelimiter.RateLimiterRegistry;
import io.github.resilience4j.ratelimiter.RequestNotPermitted;
import io.github.resilience4j.retry.Retry;
import io.github.resilience4j.retry.RetryConfig;
import io.github.resilience4j.retry.RetryRegistry;
import io.micrometer.core.instrument.MeterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.time.Duration;
import java.util.function.DoubleSupplier;
import java.util.function.Supplier;

@Component
@EnableConfigurationProperties(DistanceResilienceProperties.class)
class DistanceResilience {
    private static final String NAME = "distanceService";
    private static final Logger log = LoggerFactory.getLogger(DistanceResilience.class);

    private final MeterRegistry metrics;
    private final boolean enabled;
    private final Retry retry;
    private final CircuitBreaker circuit;
    private final Bulkhead bulkhead;
    private final RateLimiter rateLimiter;

    DistanceResilience(DistanceResilienceProperties settings, MeterRegistry metrics) {
        this.metrics = metrics;
        enabled = settings.enabled();
        var retries = RetryRegistry.of(RetryConfig.custom()
                .maxAttempts(settings.retryAttempts())
                .waitDuration(settings.retryDelay())
                .retryOnException(DistanceResilience::isTransient)
                .build());
        var circuits = CircuitBreakerRegistry.of(CircuitBreakerConfig.custom()
                .slidingWindowSize(settings.circuitWindowSize())
                .minimumNumberOfCalls(settings.circuitWindowSize())
                .failureRateThreshold(settings.circuitFailureRate())
                .waitDurationInOpenState(settings.circuitOpenDuration())
                .permittedNumberOfCallsInHalfOpenState(settings.circuitHalfOpenCalls())
                .ignoreException(error -> !isTransient(error))
                .build());
        var bulkheads = BulkheadRegistry.of(BulkheadConfig.custom()
                .maxConcurrentCalls(settings.bulkheadMaxConcurrentCalls())
                .maxWaitDuration(Duration.ZERO)
                .build());
        var rateLimiters = RateLimiterRegistry.of(RateLimiterConfig.custom()
                .limitForPeriod(settings.rateLimit())
                .limitRefreshPeriod(settings.rateLimitPeriod())
                .timeoutDuration(Duration.ZERO)
                .build());

        retry = retries.retry(NAME);
        circuit = circuits.circuitBreaker(NAME);
        bulkhead = bulkheads.bulkhead(NAME);
        rateLimiter = rateLimiters.rateLimiter(NAME);
        circuit.getEventPublisher().onStateTransition(event ->
                log.info("Distance service circuit: {}", event.getStateTransition()));

        if (enabled) {
            TaggedRetryMetrics.ofRetryRegistry(retries).bindTo(metrics);
            TaggedCircuitBreakerMetrics.ofCircuitBreakerRegistry(circuits).bindTo(metrics);
            TaggedBulkheadMetrics.ofBulkheadRegistry(bulkheads).bindTo(metrics);
            TaggedRateLimiterMetrics.ofRateLimiterRegistry(rateLimiters).bindTo(metrics);
        }
    }

    double execute(Supplier<Double> remote, DoubleSupplier fallback) {
        // A retry gets a fresh permit. The bulkhead slot is released before retry backoff.
        Supplier<Double> call = enabled
                ? Retry.decorateSupplier(retry, Bulkhead.decorateSupplier(bulkhead,
                        CircuitBreaker.decorateSupplier(circuit, RateLimiter.decorateSupplier(rateLimiter, remote))))
                : remote;
        try {
            return call.get();
        } catch (BulkheadFullException exception) {
            return useFallback("bulkhead", fallback);
        } catch (CallNotPermittedException exception) {
            return useFallback("circuit_open", fallback);
        } catch (RequestNotPermitted exception) {
            return useFallback("rate_limit", fallback);
        } catch (RestClientException exception) {
            if (enabled && isTransient(exception)) {
                return useFallback("remote_failure", fallback);
            }
            throw new DistanceServiceUnavailableException(exception);
        }
    }

    private double useFallback(String reason, DoubleSupplier fallback) {
        metrics.counter("vros.distance.fallbacks", "reason", reason).increment();
        return fallback.getAsDouble();
    }

    private static boolean isTransient(Throwable error) {
        if (error instanceof ResourceAccessException) {
            return true;
        }
        if (error instanceof RestClientResponseException response) {
            return switch (response.getStatusCode().value()) {
                case 408, 500, 502, 503, 504 -> true;
                default -> false;
            };
        }
        return false;
    }
}
