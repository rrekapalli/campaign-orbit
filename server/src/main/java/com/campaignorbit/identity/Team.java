package com.campaignorbit.identity;

import com.campaignorbit.common.Ids;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.util.UUID;

@Entity
@Table(name = "team")
public class Team {
    @Id
    private UUID id;
    @Column(nullable = false, unique = true)
    private String name;

    @PrePersist
    void pre() {
        if (id == null) {
            id = Ids.newId();
        }
    }

    public UUID getId() { return id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
}
