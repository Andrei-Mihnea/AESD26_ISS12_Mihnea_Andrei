package com.example.lab4.routing.internal.commands.scenarios;

import com.example.lab4.routing.internal.domain.Scenario;
import com.example.lab4.application.cqrs.Command;

public record SaveScenarioCommand(Scenario scenario) implements Command<Scenario> {}
