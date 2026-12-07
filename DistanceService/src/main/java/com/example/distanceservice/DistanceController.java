package com.example.distanceservice;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
class DistanceController {
    private static final double EARTH_RADIUS_KM = 6_371.0088;

    @GetMapping("/api/distance")
    DistanceResponse estimate(@RequestParam double fromLat, @RequestParam double fromLon,
                              @RequestParam double toLat, @RequestParam double toLon) {
        return new DistanceResponse(distance(new Coordinate(fromLat, fromLon), new Coordinate(toLat, toLon)));
    }

    @PostMapping("/api/distance/round-trip")
    DistanceResponse estimateRoundTrip(@RequestBody RoundTripRequest request) {
        Coordinate depot = requiredCoordinate(request.depot());
        if (request.stops() == null || request.stops().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "At least one stop is required");
        }
        Coordinate previous = depot;
        double totalKm = 0;
        for (Coordinate point : request.stops()) {
            Coordinate stop = requiredCoordinate(point);
            totalKm += distance(previous, stop);
            previous = stop;
        }
        return new DistanceResponse(totalKm + distance(previous, depot));
    }

    private static double distance(Coordinate from, Coordinate to) {
        double fromLat = from.latitude();
        double toLat = to.latitude();
        double lat1 = Math.toRadians(fromLat);
        double lat2 = Math.toRadians(toLat);
        double haversine = Math.pow(Math.sin((lat2 - lat1) / 2), 2)
                + Math.cos(lat1) * Math.cos(lat2)
                * Math.pow(Math.sin(Math.toRadians(to.longitude() - from.longitude()) / 2), 2);
        return 2 * EARTH_RADIUS_KM * Math.asin(Math.sqrt(Math.clamp(haversine, 0, 1)));
    }

    private static Coordinate requiredCoordinate(Coordinate coordinate) {
        if (coordinate == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Coordinates are required");
        }
        return coordinate;
    }

    record Coordinate(Double latitude, Double longitude) {
        Coordinate {
            if (latitude == null || longitude == null || !Double.isFinite(latitude) || !Double.isFinite(longitude)
                    || Math.abs(latitude) > 90 || Math.abs(longitude) > 180) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Coordinates are out of range");
            }
        }
    }

    record RoundTripRequest(Coordinate depot, List<Coordinate> stops) {}

    record DistanceResponse(double distanceKm) {}
}
