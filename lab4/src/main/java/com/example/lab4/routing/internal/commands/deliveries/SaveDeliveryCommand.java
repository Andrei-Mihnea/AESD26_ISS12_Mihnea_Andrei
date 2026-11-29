package com.example.lab4.routing.internal.commands.deliveries;

import com.example.lab4.routing.internal.domain.Delivery;
import com.example.lab4.application.cqrs.Command;

public record SaveDeliveryCommand(Delivery delivery) implements Command<Delivery> {}
