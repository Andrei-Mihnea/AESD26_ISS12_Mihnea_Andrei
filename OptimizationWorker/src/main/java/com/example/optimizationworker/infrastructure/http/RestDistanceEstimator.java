package com.example.optimizationworker.infrastructure.http;

import com.example.optimizationworker.application.interfaces.DistanceEstimator;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.List;
import java.util.function.DoubleSupplier;
import java.util.function.Supplier;

@Component
public class RestDistanceEstimator implements DistanceEstimator {
    private static final double EARTH_RADIUS_KM = 6_371.0088;

    private final RestClient client;
    private final DistanceResilience resilience;
    private final MeterRegistry metrics;

    RestDistanceEstimator(@Value("${optimization.worker.distance-service-url}") String baseUrl,
                          DistanceResilienceProperties settings, DistanceResilience resilience, MeterRegistry metrics) {
        this.resilience = resilience;
        this.metrics = metrics;
        var requests = new SimpleClientHttpRequestFactory();
        requests.setConnectTimeout(settings.connectTimeout());
        requests.setReadTimeout(settings.readTimeout());
        client = RestClient.builder().baseUrl(baseUrl).requestFactory(requests).build();
    }

    @Override
    public double estimate(Coordinate from, Coordinate to) {
        return estimate(() -> client.get()
                        .uri("/api/distance?fromLat={fromLat}&fromLon={fromLon}&toLat={toLat}&toLon={toLon}",
                                from.latitude(), from.longitude(), to.latitude(), to.longitude())
                        .retrieve().body(DistanceResponse.class),
                () -> localDistance(from, to));
    }

    @Override
    public double estimateRoundTrip(Coordinate depot, List<Coordinate> stops) {
        var request = new RoundTripRequest(depot, List.copyOf(stops));
        if (request.stops().isEmpty()) {
            throw new IllegalArgumentException("At least one stop is required");
        }
        // This POST only calculates a value. Repeating it has no side effects.
        return estimate(() -> client.post().uri("/api/distance/round-trip")
                        .body(request).retrieve().body(DistanceResponse.class),
                () -> localRoundTrip(request));
    }

    private double estimate(Supplier<DistanceResponse> remote, DoubleSupplier fallback) {
        return resilience.execute(() -> readDistance(remote), fallback);
    }

    private double readDistance(Supplier<DistanceResponse> remote) {
        Timer.Sample sample = Timer.start(metrics);
        String outcome = "error";
        try {
            DistanceResponse response = remote.get();
            if (response == null || response.distanceKm() == null
                    || !Double.isFinite(response.distanceKm()) || response.distanceKm() < 0) {
                throw new RestClientException("Invalid distance response");
            }
            outcome = "success";
            return response.distanceKm();
        } finally {
            sample.stop(metrics.timer("vros.distance.remote.calls", "outcome", outcome));
        }
    }

    private static double localRoundTrip(RoundTripRequest request) {
        Coordinate previous = request.depot();
        double totalKm = 0;
        for (Coordinate stop : request.stops()) {
            totalKm += localDistance(previous, stop);
            previous = stop;
        }
        return totalKm + localDistance(previous, request.depot());
    }

    private static double localDistance(Coordinate from, Coordinate to) {
        if (from.equals(to)) {
            return 0;
        }
        double fromLat = Math.toRadians(from.latitude());
        double toLat = Math.toRadians(to.latitude());
        double longitudeDelta = Math.toRadians(to.longitude() - from.longitude());
        double cosine = Math.sin(fromLat) * Math.sin(toLat)
                + Math.cos(fromLat) * Math.cos(toLat) * Math.cos(longitudeDelta);
        return EARTH_RADIUS_KM * Math.acos(Math.clamp(cosine, -1, 1));
    }

    private record RoundTripRequest(Coordinate depot, List<Coordinate> stops) {}

    private record DistanceResponse(Double distanceKm) {}
}
