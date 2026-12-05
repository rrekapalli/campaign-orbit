package com.campaignorbit.notify;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface NotificationRepository extends JpaRepository<Notification, UUID> {
    List<Notification> findTop50ByUserIdOrderByCreatedAtDesc(UUID userId);
    List<Notification> findByUserIdAndReadAtIsNull(UUID userId);
    void deleteByCreatedAtBefore(Instant cutoff);
}
