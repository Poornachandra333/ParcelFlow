package com.parcelflow.accountability.repository;

import com.parcelflow.accountability.entity.ShipmentDispute;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ShipmentDisputeRepository extends JpaRepository<ShipmentDispute, Long> {

    Page<ShipmentDispute> findAllByOrderByCreatedAtDesc(Pageable pageable);

    Page<ShipmentDispute> findAllByShipmentIdAndCustomerUserIdOrderByCreatedAtDesc(
            long shipmentId,
            long customerUserId,
            Pageable pageable);

    Page<ShipmentDispute> findAllByCustomerUserIdOrderByCreatedAtDesc(long customerUserId, Pageable pageable);
}
