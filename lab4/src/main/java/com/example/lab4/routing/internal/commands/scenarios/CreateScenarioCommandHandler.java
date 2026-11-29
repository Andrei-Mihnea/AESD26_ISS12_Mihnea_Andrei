package com.example.lab4.routing.internal.commands.scenarios;

import com.example.lab4.application.exceptions.ResourceNotFoundException;
import com.example.lab4.routing.internal.domain.Delivery;
import com.example.lab4.routing.internal.domain.Scenario;
import com.example.lab4.routing.internal.domain.Vehicle;
import com.example.lab4.routing.internal.ports.DeliveryRepository;
import com.example.lab4.routing.internal.ports.ScenarioRepository;
import com.example.lab4.routing.internal.ports.VehicleRepository;
import com.example.lab4.application.dto.ScenarioRequest;
import com.example.lab4.application.dto.ScenarioResponse;
import org.springframework.stereotype.Service;
import org.springframework.context.ApplicationEventPublisher;
import com.example.lab4.routing.api.ScenarioCreated;
import org.springframework.transaction.annotation.Transactional;
import java.util.HashSet;
import java.util.Set;
import com.example.lab4.application.cqrs.CommandHandler;

@Service
@Transactional
public class CreateScenarioCommandHandler implements CommandHandler<CreateScenarioCommand, ScenarioResponse> {
    private final ScenarioRepository scenarioRepository;
    private final VehicleRepository vehicles;
    private final DeliveryRepository deliveries;
    private final ApplicationEventPublisher events;

    public CreateScenarioCommandHandler(ScenarioRepository scenarioRepository, VehicleRepository vehicles, DeliveryRepository deliveries, ApplicationEventPublisher events) {
        this.scenarioRepository = scenarioRepository;
        this.vehicles = vehicles;
        this.deliveries = deliveries;
        this.events = events;
    }

    @Override public Class<CreateScenarioCommand> messageType() { return CreateScenarioCommand.class; }

    @Transactional
    @Override
    public ScenarioResponse handle(CreateScenarioCommand command) {
        ScenarioRequest request = command.request();
        Scenario scenario = new Scenario(request.name());
        apply(scenario, request);
        var response = ScenarioResponse.from(scenarioRepository.save(scenario));
        events.publishEvent(new ScenarioCreated(response.id(), response.name()));
        return response;
    }

    private void apply(Scenario scenario, ScenarioRequest request) {
        // Resolve every reference before changing the managed scenario.
        Set<Vehicle> selectedVehicles = new HashSet<>();
        for (Long id : request.vehicleIds()) {
            selectedVehicles.add(vehicles.findById(id).orElseThrow(() ->
                    new ResourceNotFoundException("Vehicle", id)));
        }
        Set<Delivery> selectedDeliveries = new HashSet<>();
        for (Long id : request.deliveryIds()) {
            selectedDeliveries.add(deliveries.findById(id).orElseThrow(() ->
                    new ResourceNotFoundException("Delivery", id)));
        }
        scenario.setName(request.name());
        scenario.replaceMembers(selectedVehicles, selectedDeliveries);
    }
}
