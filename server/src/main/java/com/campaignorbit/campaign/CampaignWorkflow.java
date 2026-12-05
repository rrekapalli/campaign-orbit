package com.campaignorbit.campaign;

import com.campaignorbit.common.ApiException;
import com.campaignorbit.identity.Role;

import java.util.EnumSet;
import java.util.Set;

public final class CampaignWorkflow {
    private CampaignWorkflow() {}

    public static void assertTransition(
            CampaignStatus from,
            CampaignStatus to,
            boolean requireApproval,
            boolean actorIsAuthor,
            Role role) {
        if (from == to) {
            throw ApiException.validation("The campaign is already " + from + ".");
        }
        if (!allowed(from).contains(to)) {
            throw ApiException.conflict("A " + from + " campaign cannot move to " + to + ".");
        }
        if (role != Role.ADMIN && role != Role.MANAGER) {
            throw ApiException.forbidden("Only a manager can change campaign status.");
        }
        if (to == CampaignStatus.ACTIVE && from == CampaignStatus.DRAFT && requireApproval) {
            if (actorIsAuthor) {
                throw ApiException.forbidden("The author cannot approve their own campaign.");
            }
        }
    }

    static Set<CampaignStatus> allowed(CampaignStatus from) {
        return switch (from) {
            case DRAFT -> EnumSet.of(CampaignStatus.ACTIVE, CampaignStatus.CANCELLED);
            case ACTIVE -> EnumSet.of(CampaignStatus.PAUSED, CampaignStatus.COMPLETED, CampaignStatus.CANCELLED);
            case PAUSED -> EnumSet.of(CampaignStatus.ACTIVE, CampaignStatus.COMPLETED, CampaignStatus.CANCELLED);
            case COMPLETED -> EnumSet.noneOf(CampaignStatus.class);
            case CANCELLED -> EnumSet.noneOf(CampaignStatus.class);
        };
    }
}
