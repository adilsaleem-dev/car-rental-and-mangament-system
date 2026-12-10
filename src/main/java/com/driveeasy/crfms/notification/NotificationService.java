package com.driveeasy.crfms.notification;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * DIP: Depends on List<Notifier> abstraction injected by Spring.
 */
@Service
@RequiredArgsConstructor
public class NotificationService {

    private final List<Notifier> notifiers;
    private final InAppNotificationRepository inAppRepository;

    public void notifyUser(String recipientEmail, String message) {
        for (Notifier notifier : notifiers) {
            notifier.send(recipientEmail, message);
        }
    }

    public void notifyInApp(String recipientEmail, String message, String category) {
        inAppRepository.save(new InAppNotification(recipientEmail, message, category));
    }

    public List<InAppNotification> getRecentForUser(String email) {
        return inAppRepository.findTop15ByRecipientEmailOrderByCreatedAtDesc(email);
    }

    public long getUnreadCount(String email) {
        return inAppRepository.countByRecipientEmailAndReadFlagFalse(email);
    }

    @Transactional
    public void markAllRead(String email) {
        List<InAppNotification> unread = inAppRepository.findByRecipientEmailAndReadFlagFalse(email);
        for (InAppNotification n : unread) {
            n.setReadFlag(true);
        }
        inAppRepository.saveAll(unread);
    }
}
