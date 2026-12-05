package com.campaignorbit.lead;

import com.campaignorbit.common.Ids;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "lead")
public class Lead {
    @Id
    private UUID id;
    @Column(nullable = false)
    private UUID campaignId;
    private UUID trackingLinkId;
    private UUID capturedByUserId;
    @Column(nullable = false)
    private UUID ownerUserId;
    @Column(nullable = false)
    private String name;
    private String phone;
    private String email;
    private String note;
    @Column(nullable = false)
    private String status;
    @Column(precision = 14, scale = 2)
    private BigDecimal wonAmount;
    private LocalDate wonOn;
    private String externalRef;
    private String lostReason;
    @Column(nullable = false)
    private Instant createdAt;
    @Column(nullable = false)
    private Instant updatedAt;

    @PrePersist
    void pre() {
        if (id == null) id = Ids.newId();
        Instant now = Instant.now();
        if (createdAt == null) createdAt = now;
        updatedAt = now;
        if (status == null) status = "NEW";
    }

    @PreUpdate
    void touch() { updatedAt = Instant.now(); }

    public UUID getId() { return id; }
    public UUID getCampaignId() { return campaignId; }
    public void setCampaignId(UUID campaignId) { this.campaignId = campaignId; }
    public UUID getTrackingLinkId() { return trackingLinkId; }
    public void setTrackingLinkId(UUID trackingLinkId) { this.trackingLinkId = trackingLinkId; }
    public UUID getCapturedByUserId() { return capturedByUserId; }
    public void setCapturedByUserId(UUID capturedByUserId) { this.capturedByUserId = capturedByUserId; }
    public UUID getOwnerUserId() { return ownerUserId; }
    public void setOwnerUserId(UUID ownerUserId) { this.ownerUserId = ownerUserId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public BigDecimal getWonAmount() { return wonAmount; }
    public void setWonAmount(BigDecimal wonAmount) { this.wonAmount = wonAmount; }
    public LocalDate getWonOn() { return wonOn; }
    public void setWonOn(LocalDate wonOn) { this.wonOn = wonOn; }
    public String getExternalRef() { return externalRef; }
    public void setExternalRef(String externalRef) { this.externalRef = externalRef; }
    public String getLostReason() { return lostReason; }
    public void setLostReason(String lostReason) { this.lostReason = lostReason; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
