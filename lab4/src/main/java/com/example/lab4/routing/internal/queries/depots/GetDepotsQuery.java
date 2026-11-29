package com.example.lab4.routing.internal.queries.depots;

import com.example.lab4.routing.internal.domain.Depot;
import java.util.List;
import com.example.lab4.application.cqrs.Query;

public record GetDepotsQuery() implements Query<List<Depot>> {}
