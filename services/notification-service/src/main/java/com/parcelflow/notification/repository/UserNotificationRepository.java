package com.parcelflow.notification.repository;

import com.parcelflow.notification.entity.UserNotification;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserNotificationRepository extends JpaRepository<UserNotification, Long> {

    boolean existsByRecipientUserIdAndSourceEventId(long recipientUserId, long sourceEventId);

    Page<UserNotification> findAllByRecipientUserIdOrderByCreatedAtDescIdDesc(
            long recipientUserId,
            Pageable pageable);

    Page<UserNotification> findAllByOrderByCreatedAtDescIdDesc(Pageable pageable);

    java.util.Optional<UserNotification> findByIdAndRecipientUserId(long id, long recipientUserId);
}
