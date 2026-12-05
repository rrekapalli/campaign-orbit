package com.campaignorbit.campaign;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Optional;
import java.util.UUID;

public interface CampaignRepository extends JpaRepository<Campaign, UUID>, JpaSpecificationExecutor<Campaign> {
    boolean existsByCodeIgnoreCase(String code);
    Optional<Campaign> findByCodeIgnoreCase(String code);
}
