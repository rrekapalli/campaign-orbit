package com.campaignorbit.campaign;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ActivityRepository extends JpaRepository<Activity, UUID> {
    List<Activity> findByCampaignIdOrderByDueOnAsc(UUID campaignId);
    List<Activity> findByAssigneeUserIdAndStatusNot(UUID assigneeUserId, String status);
}
