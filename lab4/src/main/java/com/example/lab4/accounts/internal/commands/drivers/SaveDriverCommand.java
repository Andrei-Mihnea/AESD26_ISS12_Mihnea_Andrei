package com.example.lab4.accounts.internal.commands.drivers;

import com.example.lab4.accounts.model.User;
import com.example.lab4.application.cqrs.Command;

public record SaveDriverCommand(User driver) implements Command<User> {}
