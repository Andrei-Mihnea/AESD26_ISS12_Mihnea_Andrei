package com.example.lab4.routing.internal.queries.deliveries;

import com.example.lab4.routing.internal.domain.Delivery;
import com.example.lab4.routing.internal.domain.DeliverySearchCriteria;
import java.util.List;
import com.example.lab4.application.cqrs.Query;

public record SearchDeliveriesQuery(DeliverySearchCriteria criteria) implements Query<List<Delivery>> {}
