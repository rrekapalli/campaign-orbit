package com.campaignorbit.notify;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

@Service
public class Notifier {
    private final NotificationRepository notifications;

    public Notifier(NotificationRepository notifications) {
        this.notifications = notifications;
    }

    @Transactional
    public void notify(UUID userId, String title, String path) {
        Notification note = new Notification();
        note.setUserId(userId);
        note.setTitle(title);
        note.setRecordPath(path);
        notifications.save(note);
        notifications.deleteByCreatedAtBefore(Instant.now().minus(90, ChronoUnit.DAYS));
    }
}
