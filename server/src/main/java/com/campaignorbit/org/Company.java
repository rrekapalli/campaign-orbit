package com.campaignorbit.org;

import com.campaignorbit.common.Ids;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.util.UUID;

@Entity
@Table(name = "company")
public class Company {
    @Id
    private UUID id;
    @Column(nullable = false)
    private String name;
    private String logoPath;
    @Column(nullable = false)
    private String timeZone;
    @Column(nullable = false, length = 3)
    private String currencyCode;
    @Column(nullable = false)
    private boolean campaignsRequireApproval;
    private String defaultFormHeading;

    @PrePersist
    void pre() {
        if (id == null) {
            id = Ids.newId();
        }
    }

    public UUID getId() { return id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getLogoPath() { return logoPath; }
    public void setLogoPath(String logoPath) { this.logoPath = logoPath; }
    public String getTimeZone() { return timeZone; }
    public void setTimeZone(String timeZone) { this.timeZone = timeZone; }
    public String getCurrencyCode() { return currencyCode; }
    public void setCurrencyCode(String currencyCode) { this.currencyCode = currencyCode; }
    public boolean isCampaignsRequireApproval() { return campaignsRequireApproval; }
    public void setCampaignsRequireApproval(boolean campaignsRequireApproval) { this.campaignsRequireApproval = campaignsRequireApproval; }
    public String getDefaultFormHeading() { return defaultFormHeading; }
    public void setDefaultFormHeading(String defaultFormHeading) { this.defaultFormHeading = defaultFormHeading; }
}
