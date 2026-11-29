package com.example.lab4.accounts.internal.queries.users;

import com.example.lab4.accounts.model.User;
import java.util.Optional;
import com.example.lab4.application.cqrs.Query;

public record GetUserByIdQuery(Long id) implements Query<Optional<User>> {}
