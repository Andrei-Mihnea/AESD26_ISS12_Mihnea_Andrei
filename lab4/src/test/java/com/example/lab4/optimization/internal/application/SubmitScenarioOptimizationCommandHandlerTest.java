package com.example.lab4.optimization.internal.application;

import com.example.lab4.application.exceptions.ResourceNotFoundException;
import com.example.vros.messaging.*;
import com.example.lab4.optimization.internal.application.ports.OptimizationRequestPublisher;
import com.example.lab4.optimization.internal.application.OptimizationJobService;
import org.junit.jupiter.api.Test;
import com.example.lab4.routing.api.ScenarioSnapshots;
import java.util.List;
import org.mockito.ArgumentCaptor;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SubmitScenarioOptimizationCommandHandlerTest {
    @Test void missingScenarioDoesNotPublish() {
        var repository = mock(ScenarioSnapshots.class);
        var publisher = mock(OptimizationRequestPublisher.class);
        var jobs = mock(OptimizationJobService.class);
        when(repository.get(999L)).thenThrow(new ResourceNotFoundException("Scenario", 999L));
        assertThrows(ResourceNotFoundException.class, () -> new SubmitScenarioOptimizationCommandHandler(repository, publisher, jobs).handle(new SubmitScenarioOptimizationCommand(999L)));
        verifyNoInteractions(publisher);
        verifyNoInteractions(jobs);
    }
    @Test void publishesScenarioSnapshotAndReturnsSameRequestIdAfterConfirmation() {
        var repository = mock(ScenarioSnapshots.class);
        var publisher = mock(OptimizationRequestPublisher.class);
        var jobs = mock(OptimizationJobService.class);
        when(repository.get(1L)).thenReturn(new ScenarioSnapshots.Snapshot(1L, "Test scenario",
                List.of(new ScenarioSnapshots.VehicleInput(2L, 10, "44,26")),
                List.of(new ScenarioSnapshots.DeliveryInput(3L, 3, "45,27"))));
        var result = new SubmitScenarioOptimizationCommandHandler(repository, publisher, jobs).handle(new SubmitScenarioOptimizationCommand(1L));
        var captured = ArgumentCaptor.forClass(OptimizationRequest.class);
        verify(publisher).publish(captured.capture());
        verify(jobs).create(eq(result.requestId()), eq(1L), any());
        assertEquals(result.requestId(), captured.getValue().requestId());
        assertEquals("SUBMITTED", result.status());
        assertEquals("Test scenario", captured.getValue().scenarioName());
        assertEquals(10, captured.getValue().vehicles().getFirst().capacity());
        assertEquals("44,26", captured.getValue().vehicles().getFirst().depotCoordinates());
        assertEquals(3, captured.getValue().deliveries().getFirst().demand());
        assertEquals("45,27", captured.getValue().deliveries().getFirst().coordinates());
    }
}
