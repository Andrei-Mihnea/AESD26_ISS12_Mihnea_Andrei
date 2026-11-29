package com.example.lab4.accounts.internal.queries.customers;

import com.example.lab4.accounts.model.User;
import java.util.Optional;
import com.example.lab4.application.cqrs.Query;

public record FindCustomerByIdQuery(Long id) implements Query<Optional<User>> {}
