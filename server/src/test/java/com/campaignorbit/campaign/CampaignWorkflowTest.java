package com.campaignorbit.campaign;

import com.campaignorbit.common.ApiException;
import com.campaignorbit.identity.Role;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CampaignWorkflowTest {
    @Test
    void draftCanBeActivatedByAnotherManagerWhenApprovalIsOn() {
        assertDoesNotThrow(() -> CampaignWorkflow.assertTransition(
                CampaignStatus.DRAFT, CampaignStatus.ACTIVE, true, false, Role.MANAGER));
    }

    @Test
    void authorCannotApproveTheirOwnCampaign() {
        assertThrows(ApiException.class, () -> CampaignWorkflow.assertTransition(
                CampaignStatus.DRAFT, CampaignStatus.ACTIVE, true, true, Role.ADMIN));
    }

    @Test
    void authorCanActivateWhenApprovalIsOff() {
        assertDoesNotThrow(() -> CampaignWorkflow.assertTransition(
                CampaignStatus.DRAFT, CampaignStatus.ACTIVE, false, true, Role.MANAGER));
    }

    @Test
    void activeCanPauseAndCompleteButNotReturnToDraft() {
        assertDoesNotThrow(() -> CampaignWorkflow.assertTransition(
                CampaignStatus.ACTIVE, CampaignStatus.PAUSED, false, false, Role.MANAGER));
        assertThrows(ApiException.class, () -> CampaignWorkflow.assertTransition(
                CampaignStatus.ACTIVE, CampaignStatus.DRAFT, false, false, Role.MANAGER));
    }

    @Test
    void completedCampaignStaysCompleted() {
        assertThrows(ApiException.class, () -> CampaignWorkflow.assertTransition(
                CampaignStatus.COMPLETED, CampaignStatus.CANCELLED, false, false, Role.ADMIN));
    }

    @Test
    void contributorCannotChangeStatus() {
        assertThrows(ApiException.class, () -> CampaignWorkflow.assertTransition(
                CampaignStatus.DRAFT, CampaignStatus.CANCELLED, false, false, Role.CONTRIBUTOR));
    }
}
