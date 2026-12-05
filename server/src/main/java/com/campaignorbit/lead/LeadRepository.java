package com.campaignorbit.lead;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.UUID;

public interface LeadRepository extends JpaRepository<Lead, UUID>, JpaSpecificationExecutor<Lead> {
    boolean existsByCampaignIdAndEmailIgnoreCaseAndStatusNotIn(UUID campaignId, String email, java.util.Collection<String> closed);
    boolean existsByCampaignIdAndPhoneAndStatusNotIn(UUID campaignId, String phone, java.util.Collection<String> closed);
}
