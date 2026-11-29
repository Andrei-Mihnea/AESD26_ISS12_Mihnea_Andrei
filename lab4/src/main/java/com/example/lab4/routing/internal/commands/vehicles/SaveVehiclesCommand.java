package com.example.lab4.routing.internal.commands.vehicles;

import com.example.lab4.routing.internal.domain.Vehicle;
import java.util.List;
import com.example.lab4.application.cqrs.Command;

public record SaveVehiclesCommand(Iterable<Vehicle> vehicles) implements Command<List<Vehicle>> {}
