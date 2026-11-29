package com.example.lab4.accounts.internal.commands.customers;

import com.example.lab4.application.cqrs.Command;

public record DeleteCustomerByIdCommand(Long id) implements Command<Void> {}
