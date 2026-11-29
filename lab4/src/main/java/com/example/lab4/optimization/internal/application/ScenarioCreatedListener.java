package com.example.lab4.optimization.internal.application;

import com.example.lab4.routing.api.ScenarioCreated;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

@Component
class ScenarioCreatedListener {
    private static final Logger log = LoggerFactory.getLogger(ScenarioCreatedListener.class);

    @ApplicationModuleListener
    void on(ScenarioCreated event) {
        log.info("Scenario {} ({}) created and available for optimization submission", event.scenarioId(), event.name());
    }
}
