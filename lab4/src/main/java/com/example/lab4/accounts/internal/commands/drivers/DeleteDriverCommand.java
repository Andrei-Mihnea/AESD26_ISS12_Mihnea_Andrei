package com.example.lab4.accounts.internal.commands.drivers;

import com.example.lab4.application.cqrs.Command;

public record DeleteDriverCommand(Long id) implements Command<Void> {}
