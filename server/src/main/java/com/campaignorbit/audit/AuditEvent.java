package com.campaignorbit.audit;

import com.campaignorbit.common.Ids;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "audit_event")
public class AuditEvent {
    @Id
    private UUID id;
    @Column(name = "at", nullable = false)
    private Instant at;
    private UUID actorUserId;
    @Column(nullable = false)
    private String action;
    @Column(nullable = false)
    private String entityType;
    @Column(nullable = false)
    private UUID entityId;
    @Column(columnDefinition = "text")
    private String detail;

    @PrePersist
    void pre() {
        if (id == null) id = Ids.newId();
        if (at == null) at = Instant.now();
    }

    public UUID getId() { return id; }
    public Instant getAt() { return at; }
    public UUID getActorUserId() { return actorUserId; }
    public void setActorUserId(UUID actorUserId) { this.actorUserId = actorUserId; }
    public String getAction() { return action; }
    public void setAction(String action) { this.action = action; }
    public String getEntityType() { return entityType; }
    public void setEntityType(String entityType) { this.entityType = entityType; }
    public UUID getEntityId() { return entityId; }
    public void setEntityId(UUID entityId) { this.entityId = entityId; }
    public String getDetail() { return detail; }
    public void setDetail(String detail) { this.detail = detail; }
}
