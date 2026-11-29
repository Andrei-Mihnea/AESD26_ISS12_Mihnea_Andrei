package com.example.lab4.routing.internal.persistence;

import com.example.lab4.routing.internal.domain.Delivery;
import com.example.lab4.routing.internal.ports.DeliveryRepository;
import org.springframework.data.jpa.repository.JpaRepository;

public interface JpaDeliveryRepository extends JpaRepository<Delivery, Long>, DeliveryRepository, IDeliverySearchRepository {
    java.util.List<Delivery> findByCustomer_IdOrderByIdAsc(Long customerId);
    boolean existsByCustomer_IdAndNotes(Long customerId, String notes);
}
