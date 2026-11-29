package com.example.lab4.optimization.internal.application;

import com.example.lab4.optimization.api.OptimizationSubmission;
import com.example.lab4.routing.api.ScenarioSnapshots;
import com.example.vros.messaging.OptimizationRequest;
import com.example.lab4.optimization.internal.application.ports.OptimizationRequestPublisher;
import com.example.lab4.optimization.internal.application.OptimizationJobService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;
import java.util.UUID;
import com.example.lab4.application.cqrs.CommandHandler;

@Service
@Transactional
public class SubmitScenarioOptimizationCommandHandler implements CommandHandler<SubmitScenarioOptimizationCommand, OptimizationSubmission> {
    private final ScenarioSnapshots scenarios;
    private final OptimizationRequestPublisher publisher;
    private final OptimizationJobService jobs;

    public SubmitScenarioOptimizationCommandHandler(ScenarioSnapshots scenarios, OptimizationRequestPublisher publisher,
                                                    OptimizationJobService jobs) {
        this.scenarios = scenarios;
        this.publisher = publisher;
        this.jobs = jobs;
    }

    @Override public Class<SubmitScenarioOptimizationCommand> messageType() { return SubmitScenarioOptimizationCommand.class; }

    @Transactional(readOnly = true)
    @Override
    public OptimizationSubmission handle(SubmitScenarioOptimizationCommand command) {
        Long scenarioId = command.scenarioId();
        var scenario = scenarios.get(scenarioId);
        UUID requestId = UUID.randomUUID();
        Instant now = Instant.now();
        var vehicles = scenario.vehicles().stream()
                .map(vehicle -> new OptimizationRequest.VehicleInput(vehicle.id(), vehicle.capacity(), vehicle.depotCoordinates())).toList();
        var deliveries = scenario.deliveries().stream()
                .map(delivery -> new OptimizationRequest.DeliveryInput(delivery.id(), delivery.demand(), delivery.coordinates())).toList();
        var event = new OptimizationRequest(requestId, scenario.id(), scenario.name(), now, vehicles, deliveries);
        // Commit the pollable job row before publishing so a fast Worker result can always find it.
        jobs.create(requestId, scenarioId, now);
        try {
            publisher.publish(event);
        } catch (RuntimeException exception) {
            jobs.markFailed(requestId);
            throw exception;
        }
        return new OptimizationSubmission(requestId, scenarioId, "SUBMITTED", now);
    }

}
