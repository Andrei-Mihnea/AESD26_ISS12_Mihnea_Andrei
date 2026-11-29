package com.example.lab4.accounts.internal.commands.users;

import com.example.lab4.application.cqrs.Command;

public record DisableUserLoginCommand(Long id) implements Command<Void> {}
