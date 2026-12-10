package com.driveeasy.crfms.notification;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class InAppNotifier implements Notifier {

    private final InAppNotificationRepository repository;

    @Override
    public void send(String recipient, String message) {
        if (recipient == null || recipient.isBlank()) {
            return;
        }
        repository.save(new InAppNotification(recipient, message, "SYSTEM"));
    }
}
