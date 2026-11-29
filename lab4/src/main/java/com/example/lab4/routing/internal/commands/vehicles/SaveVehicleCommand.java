package com.example.lab4.routing.internal.commands.vehicles;

import com.example.lab4.routing.internal.domain.Vehicle;
import com.example.lab4.application.cqrs.Command;

public record SaveVehicleCommand(Vehicle vehicle) implements Command<Vehicle> {}
