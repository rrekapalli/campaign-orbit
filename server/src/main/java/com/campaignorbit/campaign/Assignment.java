package com.campaignorbit.campaign;

import com.campaignorbit.common.Ids;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "assignment")
public class Assignment {
    @Id
    private UUID id;
    @Column(nullable = false)
    private UUID campaignId;
    @Column(nullable = false)
    private UUID userId;
    @Column(nullable = false)
    private String status;
    @Column(nullable = false)
    private Instant createdAt;

    @PrePersist
    void pre() {
        if (id == null) id = Ids.newId();
        if (createdAt == null) createdAt = Instant.now();
        if (status == null) status = "ACTIVE";
    }

    public UUID getId() { return id; }
    public UUID getCampaignId() { return campaignId; }
    public void setCampaignId(UUID campaignId) { this.campaignId = campaignId; }
    public UUID getUserId() { return userId; }
    public void setUserId(UUID userId) { this.userId = userId; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Instant getCreatedAt() { return createdAt; }
    public boolean isActive() { return "ACTIVE".equals(status); }
}
