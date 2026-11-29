package com.example.lab4.accounts.internal.commands.customers;

import com.example.lab4.accounts.model.User;
import java.util.List;
import com.example.lab4.application.cqrs.Command;

public record SaveCustomersCommand(Iterable<User> customers) implements Command<List<User>> {}
