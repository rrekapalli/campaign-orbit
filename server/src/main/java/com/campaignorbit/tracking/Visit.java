package com.campaignorbit.tracking;

import com.campaignorbit.common.Ids;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "visit")
public class Visit {
    @Id
    private UUID id;
    @Column(nullable = false)
    private UUID trackingLinkId;
    @Column(nullable = false)
    private Instant visitedAt;
    private String userAgentFamily;
    private String ipHash;
    private String dedupeKey;

    @PrePersist
    void pre() {
        if (id == null) id = Ids.newId();
        if (visitedAt == null) visitedAt = Instant.now();
    }

    public UUID getId() { return id; }
    public void setTrackingLinkId(UUID trackingLinkId) { this.trackingLinkId = trackingLinkId; }
    public void setVisitedAt(Instant visitedAt) { this.visitedAt = visitedAt; }
    public void setUserAgentFamily(String userAgentFamily) { this.userAgentFamily = userAgentFamily; }
    public void setIpHash(String ipHash) { this.ipHash = ipHash; }
    public void setDedupeKey(String dedupeKey) { this.dedupeKey = dedupeKey; }
    public Instant getVisitedAt() { return visitedAt; }
}
