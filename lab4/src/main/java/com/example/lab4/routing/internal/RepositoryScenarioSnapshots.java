package com.example.lab4.routing.internal;

import com.example.lab4.application.exceptions.ResourceNotFoundException;
import com.example.lab4.routing.api.ScenarioSnapshots;
import com.example.lab4.routing.internal.domain.Delivery;
import com.example.lab4.routing.internal.domain.Vehicle;
import com.example.lab4.routing.internal.ports.ScenarioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.Comparator;

@Service
class RepositoryScenarioSnapshots implements ScenarioSnapshots {
    private final ScenarioRepository scenarios;

    RepositoryScenarioSnapshots(ScenarioRepository scenarios) {
        this.scenarios = scenarios;
    }

    @Override
    @Transactional(readOnly = true)
    public Snapshot get(Long id) {
        var scenario = scenarios.findById(id).orElseThrow(() -> new ResourceNotFoundException("Scenario", id));
        var vehicles = scenario.getVehicles().stream().sorted(Comparator.comparing(Vehicle::getId))
                .map(vehicle -> new VehicleInput(vehicle.getId(), vehicle.getCapacity(), vehicle.getDepot().getCoordinates()))
                .toList();
        var deliveries = scenario.getDeliveries().stream().sorted(Comparator.comparing(Delivery::getId))
                .map(delivery -> new DeliveryInput(delivery.getId(), delivery.getQuantity(), delivery.getCustomer().getCoordinates()))
                .toList();
        return new Snapshot(scenario.getId(), scenario.getName(), vehicles, deliveries);
    }
}
