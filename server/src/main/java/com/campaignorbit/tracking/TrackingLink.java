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
@Table(name = "tracking_link")
public class TrackingLink {
    @Id
    private UUID id;
    @Column(nullable = false)
    private UUID assignmentId;
    @Column(nullable = false, unique = true)
    private String token;
    @Column(nullable = false)
    private String status;
    @Column(nullable = false)
    private Instant createdAt;

    @PrePersist
    void pre() {
        if (id == null) id = Ids.newId();
        if (createdAt == null) createdAt = Instant.now();
        if (status == null) status = "LIVE";
    }

    public UUID getId() { return id; }
    public UUID getAssignmentId() { return assignmentId; }
    public void setAssignmentId(UUID assignmentId) { this.assignmentId = assignmentId; }
    public String getToken() { return token; }
    public void setToken(String token) { this.token = token; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Instant getCreatedAt() { return createdAt; }
    public boolean isLive() { return "LIVE".equals(status); }
}
