package com.example.lab4.optimization.internal;

import com.example.lab4.routing.internal.ports.ScenarioRepository;

// Deliberate test-only dependency on Routing's private repository.
class ForbiddenScenarioRepositoryAccess {
    ScenarioRepository repository;
}
