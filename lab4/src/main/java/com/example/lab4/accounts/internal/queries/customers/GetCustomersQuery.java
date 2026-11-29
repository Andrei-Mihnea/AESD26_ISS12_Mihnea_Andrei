package com.example.lab4.accounts.internal.queries.customers;

import com.example.lab4.accounts.model.User;
import java.util.List;
import com.example.lab4.application.cqrs.Query;

public record GetCustomersQuery() implements Query<List<User>> {}
