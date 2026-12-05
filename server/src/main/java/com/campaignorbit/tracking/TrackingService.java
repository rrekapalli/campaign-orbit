package com.campaignorbit.tracking;

import com.campaignorbit.campaign.Assignment;
import com.campaignorbit.campaign.AssignmentRepository;
import com.campaignorbit.campaign.Campaign;
import com.campaignorbit.campaign.CampaignStatus;
import com.campaignorbit.common.ApiException;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayOutputStream;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;

@Service
public class TrackingService {
    private final TrackingLinkRepository links;
    private final VisitRepository visits;
    private final AssignmentRepository assignments;
    private final String publicBase;
    private final SecureRandom random = new SecureRandom();

    public TrackingService(
            TrackingLinkRepository links,
            VisitRepository visits,
            AssignmentRepository assignments,
            @Value("${campaign.public-base-url}") String publicBase) {
        this.links = links;
        this.visits = visits;
        this.assignments = assignments;
        this.publicBase = publicBase.endsWith("/") ? publicBase.substring(0, publicBase.length() - 1) : publicBase;
    }

    @Transactional
    public void issueForActiveCampaign(Campaign campaign) {
        if (campaign.getStatus() != CampaignStatus.ACTIVE) {
            return;
        }
        for (Assignment assignment : assignments.findByCampaignId(campaign.getId())) {
            if (assignment.isActive()) {
                ensureLive(assignment);
            }
        }
    }

    @Transactional
    public TrackingLink ensureLive(Assignment assignment) {
        return links.findFirstByAssignmentIdAndStatus(assignment.getId(), "LIVE").orElseGet(() -> {
            TrackingLink link = new TrackingLink();
            link.setAssignmentId(assignment.getId());
            link.setToken(newToken());
            link.setStatus("LIVE");
            return links.save(link);
        });
    }

    @Transactional
    public void revokeAssignment(Assignment assignment) {
        assignment.setStatus("REVOKED");
        links.findFirstByAssignmentIdAndStatus(assignment.getId(), "LIVE").ifPresent(link -> link.setStatus("REVOKED"));
    }

    public String url(TrackingLink link) {
        return publicBase + "/t/" + link.getToken();
    }

    public byte[] qr(TrackingLink link) {
        try {
            BitMatrix matrix = new QRCodeWriter().encode(url(link), BarcodeFormat.QR_CODE, 320, 320);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            MatrixToImageWriter.writeToStream(matrix, "PNG", out);
            return out.toByteArray();
        } catch (Exception ex) {
            throw new IllegalStateException("QR generation failed", ex);
        }
    }

    public record Resolved(TrackingLink link, Campaign campaign, Assignment assignment) {}

    public TrackingLink requireToken(String token) {
        return links.findByToken(token).orElseThrow(() -> ApiException.notFound());
    }

    @Transactional
    public boolean recordVisit(TrackingLink link, String userAgent, String ip, String dedupeKey) {
        if (dedupeKey != null && visits.countRecent(link.getId(), dedupeKey, Instant.now().minus(30, ChronoUnit.MINUTES)) > 0) {
            return false;
        }
        Visit visit = new Visit();
        visit.setTrackingLinkId(link.getId());
        visit.setVisitedAt(Instant.now());
        visit.setUserAgentFamily(family(userAgent));
        visit.setIpHash(ip == null ? null : sha(ip));
        visit.setDedupeKey(dedupeKey);
        visits.save(visit);
        return true;
    }

    public List<TrackingLink> linksFor(UUID assignmentId) {
        return links.findByAssignmentIdOrderByCreatedAtDesc(assignmentId);
    }

    public static String family(String userAgent) {
        if (userAgent == null) {
            return "unknown";
        }
        String ua = userAgent.toLowerCase();
        if (ua.contains("wv") || ua.contains("webview")) return "webview";
        if (ua.contains("edg")) return "edge";
        if (ua.contains("chrome")) return "chrome";
        if (ua.contains("safari")) return "safari";
        if (ua.contains("firefox")) return "firefox";
        return "other";
    }

    private String newToken() {
        byte[] bytes = new byte[9];
        random.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static String sha(String raw) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(raw.getBytes()));
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
        }
    }
}
