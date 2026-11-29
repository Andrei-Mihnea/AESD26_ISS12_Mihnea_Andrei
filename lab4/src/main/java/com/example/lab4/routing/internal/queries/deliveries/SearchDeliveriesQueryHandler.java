package com.example.lab4.routing.internal.queries.deliveries;

import com.example.lab4.routing.internal.domain.Delivery;
import com.example.lab4.routing.internal.domain.DeliverySearchCriteria;
import com.example.lab4.routing.internal.ports.DeliveryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import com.example.lab4.application.cqrs.QueryHandler;

@Service
@Transactional(readOnly = true)
public class SearchDeliveriesQueryHandler implements QueryHandler<SearchDeliveriesQuery, List<Delivery>> {
    private final DeliveryRepository deliveryRepository;

    public SearchDeliveriesQueryHandler(DeliveryRepository deliveryRepository) {
        this.deliveryRepository = deliveryRepository;
    }

    @Override public Class<SearchDeliveriesQuery> messageType() { return SearchDeliveriesQuery.class; }

    @Override
    public List<Delivery> handle(SearchDeliveriesQuery query) {
        DeliverySearchCriteria criteria = query.criteria();
        return deliveryRepository.search(criteria);
    }

}
