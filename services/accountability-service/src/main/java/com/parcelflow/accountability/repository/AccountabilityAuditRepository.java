package com.parcelflow.accountability.repository;

import com.parcelflow.accountability.entity.AccountabilityAuditEvent;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AccountabilityAuditRepository extends JpaRepository<AccountabilityAuditEvent, Long> {
}
