package com.example.lab4.accounts.internal.commands.users;

import com.example.lab4.accounts.model.User;
import com.example.lab4.application.cqrs.Command;

public record CreateAdministratorCommand(String name, String email, String phone) implements Command<User> {}
