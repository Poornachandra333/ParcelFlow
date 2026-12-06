package com.parcelflow.accountability.repository;

import java.util.Optional;

import com.parcelflow.accountability.entity.DeliveryOtpChallenge;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface DeliveryOtpRepository extends JpaRepository<DeliveryOtpChallenge, Long> {

    Optional<DeliveryOtpChallenge> findByShipmentId(long shipmentId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select challenge from DeliveryOtpChallenge challenge where challenge.shipmentId = :shipmentId")
    Optional<DeliveryOtpChallenge> findByShipmentIdForUpdate(@Param("shipmentId") long shipmentId);
}
