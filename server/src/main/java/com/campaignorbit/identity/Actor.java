package com.campaignorbit.identity;

import java.util.UUID;

public record Actor(UUID id, String email, String name, Role role, boolean mustChangePassword) {
    public boolean manages() {
        return role == Role.ADMIN || role == Role.MANAGER;
    }

    public boolean isAdmin() {
        return role == Role.ADMIN;
    }
}
