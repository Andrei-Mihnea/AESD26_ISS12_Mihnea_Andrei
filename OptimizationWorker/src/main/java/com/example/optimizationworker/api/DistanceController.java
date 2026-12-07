package com.example.optimizationworker.api;

import com.example.optimizationworker.application.interfaces.DistanceEstimator;
import com.example.optimizationworker.application.interfaces.DistanceEstimator.Coordinate;
import com.example.optimizationworker.infrastructure.http.DistanceServiceUnavailableException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
class DistanceController {
    private final DistanceEstimator distances;

    DistanceController(DistanceEstimator distances) {
        this.distances = distances;
    }

    @GetMapping("/api/distance")
    DistanceResponse estimate(@RequestParam double fromLat, @RequestParam double fromLon,
                              @RequestParam double toLat, @RequestParam double toLon) {
        try {
            return new DistanceResponse(distances.estimate(new Coordinate(fromLat, fromLon), new Coordinate(toLat, toLon)));
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, exception.getMessage(), exception);
        } catch (DistanceServiceUnavailableException exception) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, exception.getMessage(), exception);
        }
    }

    record DistanceResponse(double distanceKm) {}
}
