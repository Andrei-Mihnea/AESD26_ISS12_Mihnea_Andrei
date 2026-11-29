package com.example.lab4.optimization.internal.application.ports;

import com.example.lab4.optimization.internal.domain.OptimizationJobRecord;

import java.util.Optional;
import java.util.UUID;

public interface OptimizationJobRepository {
    OptimizationJobRecord save(OptimizationJobRecord job);
    Optional<OptimizationJobRecord> findById(UUID requestId);
}
