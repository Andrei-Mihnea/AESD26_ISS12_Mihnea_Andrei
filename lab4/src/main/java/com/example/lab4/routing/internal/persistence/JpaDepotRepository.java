package com.example.lab4.routing.internal.persistence;

import com.example.lab4.routing.internal.domain.Depot;
import com.example.lab4.routing.internal.ports.DepotRepository;
import org.springframework.data.jpa.repository.JpaRepository;

public interface JpaDepotRepository extends JpaRepository<Depot, Long>, DepotRepository {
    java.util.Optional<Depot> findFirstByOrderByIdAsc();
    java.util.Optional<Depot> findByName(String name);
}
