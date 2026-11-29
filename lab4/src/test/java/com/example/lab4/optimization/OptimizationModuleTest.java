package com.example.lab4.optimization;

import com.example.lab4.routing.api.ScenarioCreated;
import com.example.lab4.routing.api.ScenarioSnapshots;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.modulith.test.ApplicationModuleTest;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Duration;

import static org.awaitility.Awaitility.await;
import static org.junit.jupiter.api.Assertions.assertEquals;

@ApplicationModuleTest(webEnvironment = org.springframework.boot.test.context.SpringBootTest.WebEnvironment.NONE)
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:optimization-module;MODE=PostgreSQL",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.flyway.enabled=false",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.modulith.events.jdbc.schema-initialization.enabled=true",
        "spring.rabbitmq.listener.simple.auto-startup=false"
})
class OptimizationModuleTest {
    @MockitoBean ScenarioSnapshots scenarios;
    @MockitoBean com.example.lab4.application.cqrs.CommandBus commands;
    @MockitoBean SimpMessagingTemplate websocket;
    @Autowired ApplicationEventPublisher events;
    @Autowired TransactionTemplate transactions;
    @Autowired JdbcTemplate jdbc;

    @Test
    void storesScenarioCreatedAndMarksItCompleteAfterCommit() {
        transactions.executeWithoutResult(transaction -> {
            events.publishEvent(new ScenarioCreated(42L, "Morning deliveries"));
            assertEquals(1, publications(false));
            assertEquals(0, publications(true));
        });

        await().atMost(Duration.ofSeconds(5)).untilAsserted(() -> assertEquals(1, publications(true)));
    }

    private int publications(boolean completed) {
        String condition = completed ? " is not null" : " is null";
        return jdbc.queryForObject("select count(*) from event_publication where event_type = ? and completion_date"
                + condition, Integer.class, ScenarioCreated.class.getName());
    }
}
