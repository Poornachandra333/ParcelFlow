package com.parcelflow.tracking.repository;

import java.util.List;
import java.util.Optional;

import com.parcelflow.tracking.entity.TrackingEvent;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TrackingEventRepository extends JpaRepository<TrackingEvent, Long> {

    List<TrackingEvent> findAllByShipmentIdOrderByEventAtAscIdAsc(long shipmentId);

    Optional<TrackingEvent> findFirstByShipmentIdOrderByEventAtDescIdDesc(long shipmentId);
}
