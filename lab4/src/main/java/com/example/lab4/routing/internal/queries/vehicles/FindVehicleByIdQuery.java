package com.example.lab4.routing.internal.queries.vehicles;

import com.example.lab4.routing.internal.domain.Vehicle;
import java.util.Optional;
import com.example.lab4.application.cqrs.Query;

public record FindVehicleByIdQuery(Long id) implements Query<Optional<Vehicle>> {}
