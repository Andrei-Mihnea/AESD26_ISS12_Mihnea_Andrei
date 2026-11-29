package com.example.lab4.routing.internal.commands.depots;

import com.example.lab4.routing.internal.domain.Depot;
import com.example.lab4.application.cqrs.Command;

public record SaveDepotCommand(Depot depot) implements Command<Depot> {}
