package com.example.lab4.routing.internal.queries.depots;

import com.example.lab4.routing.internal.domain.Depot;
import java.util.Optional;
import com.example.lab4.application.cqrs.Query;

public record FindDepotByNameQuery(String name) implements Query<Optional<Depot>> {}
