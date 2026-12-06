package com.parcelflow.dispatch.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import com.parcelflow.dispatch.entity.AssignmentStatus;
import com.parcelflow.dispatch.entity.DispatchAssignment;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DispatchAssignmentRepository extends JpaRepository<DispatchAssignment, Long> {

    List<DispatchAssignment> findAllByDispatchRecord_IdOrderByAssignedAtAsc(long dispatchRecordId);

    List<DispatchAssignment> findAllByPartnerUserIdAndStatusInOrderByAssignedAtDesc(
            long partnerUserId,
            Collection<AssignmentStatus> statuses);

    Optional<DispatchAssignment> findByIdAndPartnerUserId(long id, long partnerUserId);

    Optional<DispatchAssignment> findFirstByDispatchRecord_IdAndStatusInOrderByAssignedAtDesc(
            long dispatchRecordId,
            Collection<AssignmentStatus> statuses);
}
