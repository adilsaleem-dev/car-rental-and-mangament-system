package com.driveeasy.crfms.notification;

/**
 * Dependency Inversion Principle (DIP):
 * High-level services depend on this abstraction rather than concrete SMS/Email/WhatsApp/InApp classes.
 */
public interface Notifier {
    void send(String recipient, String message);
}
