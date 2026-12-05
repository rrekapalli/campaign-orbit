package com.campaignorbit.campaign;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AssignmentRepository extends JpaRepository<Assignment, UUID> {
    List<Assignment> findByCampaignId(UUID campaignId);
    List<Assignment> findByUserIdAndStatus(UUID userId, String status);
    Optional<Assignment> findByCampaignIdAndUserId(UUID campaignId, UUID userId);
    boolean existsByCampaignIdAndUserIdAndStatus(UUID campaignId, UUID userId, String status);
}
