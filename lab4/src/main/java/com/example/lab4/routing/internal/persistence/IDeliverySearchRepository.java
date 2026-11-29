package com.example.lab4.routing.internal.persistence;

import com.example.lab4.routing.internal.domain.DeliverySearchCriteria;

import com.example.lab4.routing.internal.domain.Delivery;

import java.util.List;

public interface IDeliverySearchRepository {
    List<Delivery> search(DeliverySearchCriteria criteria);
}
