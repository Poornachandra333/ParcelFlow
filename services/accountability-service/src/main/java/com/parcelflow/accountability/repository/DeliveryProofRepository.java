package com.parcelflow.accountability.repository;

import java.util.Optional;

import com.parcelflow.accountability.entity.DeliveryProof;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DeliveryProofRepository extends JpaRepository<DeliveryProof, Long> {

    Optional<DeliveryProof> findByShipmentId(long shipmentId);
}
