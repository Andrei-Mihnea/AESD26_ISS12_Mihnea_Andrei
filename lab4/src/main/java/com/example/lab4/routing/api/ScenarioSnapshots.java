package com.example.lab4.routing.api;

import java.util.List;

public interface ScenarioSnapshots {
    Snapshot get(Long id);

    record Snapshot(Long id, String name, List<VehicleInput> vehicles, List<DeliveryInput> deliveries) {}
    record VehicleInput(Long id, int capacity, String depotCoordinates) {}
    record DeliveryInput(Long id, int demand, String coordinates) {}
}
