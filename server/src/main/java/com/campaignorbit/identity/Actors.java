package com.campaignorbit.identity;

import com.campaignorbit.common.ApiException;
import org.springframework.security.core.context.SecurityContextHolder;

public final class Actors {
    private Actors() {}

    public static Actor current() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof Actor actor)) {
            throw ApiException.unauthenticated();
        }
        return actor;
    }

    public static Actor optional() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof Actor actor)) {
            return null;
        }
        return actor;
    }
}
