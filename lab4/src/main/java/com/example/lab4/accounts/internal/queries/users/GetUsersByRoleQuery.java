package com.example.lab4.accounts.internal.queries.users;

import com.example.lab4.accounts.model.Role;
import com.example.lab4.accounts.model.User;
import java.util.List;
import com.example.lab4.application.cqrs.Query;

public record GetUsersByRoleQuery(Role role) implements Query<List<User>> {}
