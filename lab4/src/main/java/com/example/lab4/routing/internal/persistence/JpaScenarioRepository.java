package com.example.lab4.routing.internal.persistence;

import com.example.lab4.routing.internal.domain.Scenario;
import com.example.lab4.routing.internal.ports.ScenarioRepository;
import org.springframework.data.jpa.repository.JpaRepository;

public interface JpaScenarioRepository extends JpaRepository<Scenario, Long>, ScenarioRepository {
}
