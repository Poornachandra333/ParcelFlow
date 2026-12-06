package com.parcelflow.dispatch.repository;

import java.util.Optional;

import com.parcelflow.dispatch.entity.DispatchRecord;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DispatchRecordRepository extends JpaRepository<DispatchRecord, Long> {

    Optional<DispatchRecord> findByShipmentId(long shipmentId);

    boolean existsByShipmentId(long shipmentId);
}
