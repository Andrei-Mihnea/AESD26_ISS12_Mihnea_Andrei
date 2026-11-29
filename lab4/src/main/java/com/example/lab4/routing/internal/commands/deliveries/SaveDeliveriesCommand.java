package com.example.lab4.routing.internal.commands.deliveries;

import com.example.lab4.routing.internal.domain.Delivery;
import java.util.List;
import com.example.lab4.application.cqrs.Command;

public record SaveDeliveriesCommand(Iterable<Delivery> deliveries) implements Command<List<Delivery>> {}
