package com.campaignorbit.tracking;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class VisitFamilyTest {
    @Test
    void classifiesCommonAgents() {
        assertEquals("chrome", TrackingService.family("Mozilla/5.0 Chrome/120"));
        assertEquals("webview", TrackingService.family("Android wv"));
        assertEquals("unknown", TrackingService.family(null));
    }
}
