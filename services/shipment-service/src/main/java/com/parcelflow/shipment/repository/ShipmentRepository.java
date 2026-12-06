package com.parcelflow.shipment.repository;

import java.util.List;
import java.util.Optional;

import com.parcelflow.shipment.entity.Shipment;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ShipmentRepository extends JpaRepository<Shipment, Long> {

    List<Shipment> findAllByCustomerIdOrderByCreatedAtDesc(long customerId);

    Optional<Shipment> findByIdAndCustomerId(long id, long customerId);

    List<Shipment> findAll(Sort sort);
}
