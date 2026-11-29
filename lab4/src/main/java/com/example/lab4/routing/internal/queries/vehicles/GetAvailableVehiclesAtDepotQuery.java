package com.example.lab4.routing.internal.queries.vehicles;

import com.example.lab4.routing.internal.domain.Vehicle;
import java.util.List;
import com.example.lab4.application.cqrs.Query;

public record GetAvailableVehiclesAtDepotQuery(Long depotId) implements Query<List<Vehicle>> {}
