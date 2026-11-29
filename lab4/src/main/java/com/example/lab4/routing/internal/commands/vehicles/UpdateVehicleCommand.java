package com.example.lab4.routing.internal.commands.vehicles;

import com.example.lab4.application.dto.VehicleRequest;
import com.example.lab4.application.dto.VehicleResponse;
import com.example.lab4.application.cqrs.Command;

public record UpdateVehicleCommand(Long id, VehicleRequest request) implements Command<VehicleResponse> {}
