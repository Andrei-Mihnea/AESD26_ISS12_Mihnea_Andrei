package com.example.lab4.optimization.internal.infrastructure.persistence;

import com.example.lab4.optimization.internal.application.ports.OptimizationJobRepository;
import com.example.lab4.optimization.internal.domain.OptimizationJobRecord;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public class JpaOptimizationJobRepository implements OptimizationJobRepository {
    private final SpringDataOptimizationJobRepository repository;

    public JpaOptimizationJobRepository(SpringDataOptimizationJobRepository repository) {
        this.repository = repository;
    }

    @Override public OptimizationJobRecord save(OptimizationJobRecord job) { return repository.save(job); }
    @Override public Optional<OptimizationJobRecord> findById(UUID requestId) { return repository.findById(requestId); }
}
