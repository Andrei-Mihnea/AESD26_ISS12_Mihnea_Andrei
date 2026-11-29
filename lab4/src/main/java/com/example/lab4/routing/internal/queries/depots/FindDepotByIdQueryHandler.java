package com.example.lab4.routing.internal.queries.depots;

import com.example.lab4.routing.internal.domain.Depot;
import com.example.lab4.routing.internal.ports.DepotRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.Optional;
import com.example.lab4.application.cqrs.QueryHandler;

@Service
@Transactional(readOnly = true)
public class FindDepotByIdQueryHandler implements QueryHandler<FindDepotByIdQuery, Optional<Depot>> {
    private final DepotRepository depotRepository;

    public FindDepotByIdQueryHandler(DepotRepository depotRepository) {
        this.depotRepository = depotRepository;
    }

    @Override public Class<FindDepotByIdQuery> messageType() { return FindDepotByIdQuery.class; }

    @Override
    public Optional<Depot> handle(FindDepotByIdQuery query) {
        Long id = query.id();
        return depotRepository.findById(id);
    }

}
