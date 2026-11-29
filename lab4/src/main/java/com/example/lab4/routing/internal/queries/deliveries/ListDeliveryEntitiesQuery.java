package com.example.lab4.routing.internal.queries.deliveries;

import com.example.lab4.routing.internal.domain.Delivery;
import java.util.List;
import com.example.lab4.application.cqrs.Query;

public record ListDeliveryEntitiesQuery() implements Query<List<Delivery>> {}
