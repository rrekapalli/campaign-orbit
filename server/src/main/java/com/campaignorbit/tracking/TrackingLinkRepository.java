package com.campaignorbit.tracking;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TrackingLinkRepository extends JpaRepository<TrackingLink, UUID> {
    Optional<TrackingLink> findByToken(String token);
    List<TrackingLink> findByAssignmentIdOrderByCreatedAtDesc(UUID assignmentId);
    Optional<TrackingLink> findFirstByAssignmentIdAndStatus(UUID assignmentId, String status);
}
