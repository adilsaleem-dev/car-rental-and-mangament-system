package com.driveeasy.crfms.notification;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "in_app_notifications")
@Getter
@Setter
@NoArgsConstructor
public class InAppNotification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String recipientEmail;

    @Column(nullable = false, length = 500)
    private String message;

    @Column(length = 40)
    private String category = "SYSTEM";

    @Column(nullable = false)
    private boolean readFlag = false;

    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    public InAppNotification(String recipientEmail, String message, String category) {
        this.recipientEmail = recipientEmail;
        this.message = message;
        this.category = category;
    }
}
