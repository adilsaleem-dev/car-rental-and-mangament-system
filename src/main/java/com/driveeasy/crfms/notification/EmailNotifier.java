package com.driveeasy.crfms.notification;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Component
@Slf4j
public class EmailNotifier implements Notifier {
    @Override
    public void send(String recipient, String message) {
        log.info("[EMAIL -> {}] {}", recipient, message);
    }
}
