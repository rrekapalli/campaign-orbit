package com.campaignorbit.tracking;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.UUID;

public interface VisitRepository extends JpaRepository<Visit, UUID> {
    @Query("select count(v) from Visit v where v.trackingLinkId = ?1 and v.dedupeKey = ?2 and v.visitedAt > ?3")
    long countRecent(UUID trackingLinkId, String dedupeKey, Instant since);

    @Query("select count(v) from Visit v where v.trackingLinkId = ?1 and v.visitedAt >= ?2 and v.visitedAt < ?3")
    long countInRange(UUID linkId, Instant from, Instant to);
}
