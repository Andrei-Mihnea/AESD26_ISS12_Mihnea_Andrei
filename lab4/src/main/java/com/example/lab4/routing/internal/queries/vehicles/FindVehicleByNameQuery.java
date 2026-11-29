package com.example.lab4.routing.internal.queries.vehicles;

import com.example.lab4.routing.internal.domain.Vehicle;
import java.util.Optional;
import com.example.lab4.application.cqrs.Query;

public record FindVehicleByNameQuery(String name) implements Query<Optional<Vehicle>> {}
