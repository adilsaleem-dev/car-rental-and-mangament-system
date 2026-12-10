package com.driveeasy.crfms.notification;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface InAppNotificationRepository extends JpaRepository<InAppNotification, Long> {
    List<InAppNotification> findTop15ByRecipientEmailOrderByCreatedAtDesc(String recipientEmail);
    long countByRecipientEmailAndReadFlagFalse(String recipientEmail);
    List<InAppNotification> findByRecipientEmailAndReadFlagFalse(String recipientEmail);
}
