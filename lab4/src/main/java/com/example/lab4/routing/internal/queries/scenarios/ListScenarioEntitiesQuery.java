package com.example.lab4.routing.internal.queries.scenarios;

import com.example.lab4.routing.internal.domain.Scenario;
import java.util.List;
import com.example.lab4.application.cqrs.Query;

public record ListScenarioEntitiesQuery() implements Query<List<Scenario>> {}
