package com.example.optimizationworker.infrastructure.http;

import com.example.optimizationworker.application.interfaces.DistanceEstimator.Coordinate;
import com.sun.net.httpserver.HttpServer;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

@Timeout(10)
class RestDistanceEstimatorTest {
    private static final Coordinate DEPOT = new Coordinate(0, 0);
    private static final Coordinate STOP = new Coordinate(0, 1);
    private static final double LOCAL_KM = 111.195;
    private static final int REMOTE_KM = 123;

    private final SimpleMeterRegistry meters = new SimpleMeterRegistry();
    private final AtomicInteger calls = new AtomicInteger();
    private final AtomicInteger status = new AtomicInteger(200);
    private final AtomicInteger failsRemaining = new AtomicInteger();
    private final AtomicInteger inFlight = new AtomicInteger();
    private final AtomicInteger peak = new AtomicInteger();
    private final ConcurrentLinkedQueue<Long> arrivals = new ConcurrentLinkedQueue<>();

    private final ExecutorService serverThreads = Executors.newCachedThreadPool();
    private HttpServer remote;
    private String address;
    private volatile Runnable beforeResponse = () -> {};

    @BeforeEach
    void startRemote() throws IOException {
        remote = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        remote.setExecutor(serverThreads);
        remote.createContext("/api/distance", exchange -> {
            try (exchange) {
                exchange.getRequestBody().readAllBytes();
                arrivals.add(System.nanoTime());
                calls.incrementAndGet();
                peak.accumulateAndGet(inFlight.incrementAndGet(), Math::max);
                try {
                    beforeResponse.run();
                    int responseStatus = failsRemaining.getAndUpdate(n -> Math.max(n - 1, 0)) > 0
                            ? 503 : status.get();
                    byte[] body = ("{\"distanceKm\":" + REMOTE_KM + "}").getBytes(StandardCharsets.UTF_8);
                    exchange.getResponseHeaders().set("Content-Type", "application/json");
                    exchange.sendResponseHeaders(responseStatus, body.length);
                    exchange.getResponseBody().write(body);
                } finally {
                    inFlight.decrementAndGet();
                }
            }
        });
        remote.start();
        address = "http://127.0.0.1:" + remote.getAddress().getPort();
    }

    @AfterEach
    void stopRemote() {
        remote.stop(0);
        serverThreads.shutdownNow();
        meters.close();
    }

    @Test
    void retriesTemporaryFailureAfterDelayAndAcceptsRemoteResult() {
        var client = client(true, 2, 4, 20, Duration.ofSeconds(1));
        failsRemaining.set(1);
        assertEquals(REMOTE_KM, client.estimateRoundTrip(DEPOT, List.of(STOP)));

        assertEquals(2, calls.get());
        long firstAttempt = arrivals.remove();
        long secondAttempt = arrivals.remove();
        assertTrue(Duration.ofNanos(secondAttempt - firstAttempt).compareTo(Duration.ofMillis(30)) >= 0);
        assertEquals(1, meters.get("resilience4j.retry.calls").tag("kind", "successful_with_retry")
                .functionCounter().count());
        assertEquals(0, fallbackCount("remote_failure"));
    }

    @Test
    void badRequestIsNeitherRetriedNorServedFromFallback() {
        var client = client(true, 2, 4, 20, Duration.ofSeconds(1));
        status.set(400);

        assertThrows(DistanceServiceUnavailableException.class, () -> client.estimate(DEPOT, STOP));

        assertEquals(1, calls.get());
        assertEquals(0, fallbackCount("remote_failure"));
        assertEquals(0, meters.get("resilience4j.circuitbreaker.buffered.calls").tag("kind", "failed").gauge().value());
    }

    @Test
    void slowResponseTimesOutTwiceThenFallsBack() {
        var release = new CountDownLatch(1);
        beforeResponse = () -> await(release);
        var client = client(true, 2, 4, 20, Duration.ofMillis(200));

        try {
            assertEquals(LOCAL_KM, client.estimate(DEPOT, STOP), 0.001);
            assertEquals(2, meters.get("vros.distance.remote.calls").tag("outcome", "error").timer().count());
            assertEquals(2, calls.get());
            assertEquals(1, fallbackCount("remote_failure"));
        } finally {
            release.countDown();
        }
    }

    @Test
    void unreachableServiceFallsBackWhileBaselineFails() {
        var enabled = client(true, 2, 4, 20, Duration.ofSeconds(1));
        var baseline = client(false, 2, 4, 20, Duration.ofSeconds(1));
        remote.stop(0);

        assertEquals(2 * LOCAL_KM, enabled.estimateRoundTrip(DEPOT, List.of(STOP)), 0.001);
        assertEquals(2, meters.get("vros.distance.remote.calls").tag("outcome", "error").timer().count());
        assertEquals(1, fallbackCount("remote_failure"));
        assertThrows(DistanceServiceUnavailableException.class, () -> baseline.estimate(DEPOT, STOP));
        assertEquals(3, meters.get("vros.distance.remote.calls").tag("outcome", "error").timer().count());
    }

    @Test
    void circuitOpensSkipsRemoteCallsAndClosesAfterTwoSuccessfulProbes() throws InterruptedException {
        var client = client(true, 1, 4, 20, Duration.ofSeconds(1));
        assertCircuitState("closed");
        status.set(503);
        for (int attempt = 0; attempt < 4; attempt++) {
            assertEquals(LOCAL_KM, client.estimate(DEPOT, STOP), 0.001);
        }

        assertCircuitState("open");
        assertEquals(LOCAL_KM, client.estimate(DEPOT, STOP), 0.001);
        assertEquals(4, calls.get());
        assertEquals(1, fallbackCount("circuit_open"));

        status.set(200);
        Thread.sleep(1100);
        assertEquals(REMOTE_KM, client.estimate(DEPOT, STOP));
        assertCircuitState("half_open");
        assertEquals(REMOTE_KM, client.estimate(DEPOT, STOP));
        assertCircuitState("closed");
        assertEquals(6, calls.get());
    }

    @Test
    void bulkheadKeepsOneRemoteCallInFlightAndRejectsExcessImmediately() throws Exception {
        var limited = client(true, 1, 1, 20, Duration.ofSeconds(4));
        var baseline = client(false, 1, 1, 20, Duration.ofSeconds(4));
        assertConcurrentCalls(limited, 1, LOCAL_KM);
        assertEquals(1, fallbackCount("bulkhead"));
        assertConcurrentCalls(baseline, 2, REMOTE_KM);
    }

    @Test
    void rateLimiterRejectsExcessWithoutRetryWhileBaselineSendsEveryCall() {
        var limited = client(true, 2, 4, 2, Duration.ofSeconds(1));
        var baseline = client(false, 2, 4, 2, Duration.ofSeconds(1));
        assertEquals(REMOTE_KM, limited.estimate(DEPOT, STOP));
        assertEquals(REMOTE_KM, limited.estimate(DEPOT, STOP));
        assertEquals(LOCAL_KM, limited.estimate(DEPOT, STOP), 0.001);
        assertEquals(LOCAL_KM, limited.estimate(DEPOT, STOP), 0.001);
        assertEquals(2, calls.get());
        assertEquals(2, fallbackCount("rate_limit"));
        assertEquals(0, meters.get("resilience4j.ratelimiter.available.permissions").gauge().value());
        for (int request = 0; request < 4; request++) {
            assertEquals(REMOTE_KM, baseline.estimate(DEPOT, STOP));
        }
        assertEquals(6, calls.get());
    }

    private void assertConcurrentCalls(RestDistanceEstimator client, int expectedPeak, double secondResult)
            throws Exception {
        var entered = new CountDownLatch(expectedPeak);
        var firstEntered = new CountDownLatch(1);
        var release = new CountDownLatch(1);
        peak.set(0);
        beforeResponse = () -> {
            firstEntered.countDown();
            entered.countDown();
            await(release);
        };
        try (var callers = Executors.newFixedThreadPool(2)) {
            try {
                var first = callers.submit(() -> client.estimate(DEPOT, STOP));
                assertTrue(firstEntered.await(2, TimeUnit.SECONDS));
                var second = callers.submit(() -> client.estimate(DEPOT, STOP));
                assertTrue(entered.await(2, TimeUnit.SECONDS));
                if (expectedPeak == 1) {
                    assertEquals(secondResult, second.get(1, TimeUnit.SECONDS), 0.001);
                    assertFalse(first.isDone());
                    assertEquals(0, meters.get("resilience4j.bulkhead.available.concurrent.calls").gauge().value());
                }
                release.countDown();
                assertEquals(REMOTE_KM, first.get(2, TimeUnit.SECONDS));
                assertEquals(secondResult, second.get(2, TimeUnit.SECONDS), 0.001);
                assertEquals(expectedPeak, peak.get());
            } finally {
                release.countDown();
            }
        }
    }

    private RestDistanceEstimator client(boolean enabled, int attempts, int bulkheadSize, int rate, Duration readTimeout) {
        var settings = new DistanceResilienceProperties(enabled, Duration.ofMillis(250), readTimeout,
                attempts, Duration.ofMillis(30), 4, 50, Duration.ofSeconds(1),
                2, bulkheadSize, rate, Duration.ofSeconds(30));
        return new RestDistanceEstimator(address, settings, new DistanceResilience(settings, meters), meters);
    }

    private void assertCircuitState(String state) {
        assertEquals(1, meters.get("resilience4j.circuitbreaker.state").tag("state", state).gauge().value());
    }

    private double fallbackCount(String reason) {
        var counter = meters.find("vros.distance.fallbacks").tag("reason", reason).counter();
        return counter == null ? 0 : counter.count();
    }

    private static void await(CountDownLatch latch) {
        try {
            latch.await(5, TimeUnit.SECONDS);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
        }
    }
}
