package com.example.optimizationworker.application.interfaces;

import java.util.List;

public interface DistanceEstimator {
    double estimate(Coordinate from, Coordinate to);

    double estimateRoundTrip(Coordinate depot, List<Coordinate> stops);

    record Coordinate(double latitude, double longitude) {
        public Coordinate {
            if (!Double.isFinite(latitude) || !Double.isFinite(longitude)
                    || Math.abs(latitude) > 90 || Math.abs(longitude) > 180) {
                throw new IllegalArgumentException("Coordinates are out of range");
            }
        }
    }
}
