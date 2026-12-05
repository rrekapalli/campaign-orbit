package com.campaignorbit.web;

import com.campaignorbit.campaign.Assignment;
import com.campaignorbit.campaign.AssignmentRepository;
import com.campaignorbit.campaign.Campaign;
import com.campaignorbit.campaign.CampaignRepository;
import com.campaignorbit.campaign.CampaignStatus;
import com.campaignorbit.common.ApiException;
import com.campaignorbit.lead.LeadService;
import com.campaignorbit.org.CompanyRepository;
import com.campaignorbit.tracking.TrackingLink;
import com.campaignorbit.tracking.TrackingService;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.RestController;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Controller
public class PublicPages {
    private final TrackingService tracking;
    private final CampaignRepository campaigns;
    private final AssignmentRepository assignments;
    private final LeadService leads;
    private final CompanyRepository companies;
    private final ConcurrentHashMap<String, Long> hits = new ConcurrentHashMap<>();

    public PublicPages(
            TrackingService tracking, CampaignRepository campaigns, AssignmentRepository assignments,
            LeadService leads, CompanyRepository companies) {
        this.tracking = tracking;
        this.campaigns = campaigns;
        this.assignments = assignments;
        this.leads = leads;
        this.companies = companies;
    }

    @GetMapping("/t/{token}")
    String visit(@PathVariable String token, HttpServletRequest request, HttpServletResponse response) {
        TrackingLink link = tracking.requireToken(token);
        Assignment assignment = assignments.findById(link.getAssignmentId()).orElseThrow(ApiException::notFound);
        Campaign campaign = campaigns.findById(assignment.getCampaignId()).orElseThrow(ApiException::notFound);
        if (campaign.getStatus() != CampaignStatus.ACTIVE || !link.isLive()) {
            response.setContentType(MediaType.TEXT_HTML_VALUE);
            return "forward:/p/" + token;
        }
        String dedupe = cookie(request, "co_vid");
        if (dedupe == null) {
            dedupe = UUID.randomUUID().toString();
            Cookie cookie = new Cookie("co_vid", dedupe);
            cookie.setPath("/");
            cookie.setMaxAge(60 * 60 * 24 * 30);
            cookie.setHttpOnly(true);
            response.addCookie(cookie);
        }
        tracking.recordVisit(link, request.getHeader("User-Agent"), request.getRemoteAddr(), dedupe);
        if ("EXTERNAL".equals(campaign.getDestinationType()) && campaign.getExternalUrl() != null) {
            String joiner = campaign.getExternalUrl().contains("?") ? "&" : "?";
            return "redirect:" + campaign.getExternalUrl() + joiner + "co=" + URLEncoder.encode(token, StandardCharsets.UTF_8);
        }
        return "redirect:/p/" + token;
    }

    @GetMapping(value = "/p/{token}", produces = MediaType.TEXT_HTML_VALUE)
    @ResponseBody
    String form(@PathVariable String token, HttpServletRequest request) {
        try {
            Resolved resolved = resolve(token);
            if (resolved.campaign().getStatus() != CampaignStatus.ACTIVE || !resolved.link().isLive()) {
                return page("This offer is paused", "<p>This offer is not open right now.</p>");
            }
            if (cookie(request, "co_done_" + token) != null) {
                return thanks(resolved.campaign());
            }
            String title = resolved.campaign().getOfferTitle() == null ? resolved.campaign().getTitle() : resolved.campaign().getOfferTitle();
            String text = resolved.campaign().getOfferText() == null ? "" : resolved.campaign().getOfferText();
            return page(escape(title), """
                    <p>%s</p>
                    <p>Open until %s.</p>
                    <form method="post" action="/p/%s">
                      <label>Name<input name="name" required></label>
                      <label>Phone<input name="phone"></label>
                      <label>Email<input name="email" type="email"></label>
                      <label>Note<textarea name="note"></textarea></label>
                      <button type="submit">Send</button>
                    </form>
                    """.formatted(escape(text), resolved.campaign().getEndsOn(), token));
        } catch (ApiException ex) {
            return page("Link not recognised", "<p>This link is not recognised.</p>");
        }
    }

    @PostMapping(value = "/p/{token}", produces = MediaType.TEXT_HTML_VALUE)
    @ResponseBody
    String submit(@PathVariable String token, @RequestParam String name, @RequestParam(required = false) String phone,
                   @RequestParam(required = false) String email, @RequestParam(required = false) String note,
                   HttpServletRequest request, HttpServletResponse response) {
        if (cookie(request, "co_done_" + token) != null) {
            return thanks(resolve(token).campaign());
        }
        if (!allow(request.getRemoteAddr() + token)) {
            response.setStatus(429);
            return page("Slow down", "<p>Please wait a moment and try again.</p>");
        }
        Resolved resolved = resolve(token);
        try {
            leads.createFromPublic(resolved.link(), resolved.campaign(), resolved.assignment().getUserId(), name, phone, email, note);
        } catch (ApiException ex) {
            response.setStatus(ex.status().value());
            return page("Could not save", "<p>" + escape(ex.getMessage()) + "</p>");
        }
        Cookie cookie = new Cookie("co_done_" + token, "1");
        cookie.setPath("/");
        cookie.setMaxAge(60 * 30);
        cookie.setHttpOnly(true);
        response.addCookie(cookie);
        return thanks(resolved.campaign());
    }

    private Resolved resolve(String token) {
        TrackingLink link = tracking.requireToken(token);
        Assignment assignment = assignments.findById(link.getAssignmentId()).orElseThrow(ApiException::notFound);
        Campaign campaign = campaigns.findById(assignment.getCampaignId()).orElseThrow(ApiException::notFound);
        return new Resolved(link, campaign, assignment);
    }

    private String thanks(Campaign campaign) {
        String heading = companies.findAll().stream().findFirst().map(c -> c.getDefaultFormHeading()).orElse("Thank you");
        return page(escape(heading == null ? "Thank you" : heading), "<p>We have your details for " + escape(campaign.getTitle()) + ".</p>");
    }

    private boolean allow(String key) {
        long now = System.currentTimeMillis();
        Long previous = hits.put(key, now);
        return previous == null || now - previous > 2000;
    }

    private static String cookie(HttpServletRequest request, String name) {
        if (request.getCookies() == null) return null;
        for (Cookie cookie : request.getCookies()) {
            if (name.equals(cookie.getName())) return cookie.getValue();
        }
        return null;
    }

    private static String page(String title, String body) {
        return """
                <!doctype html><html><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
                <title>%s</title>
                <style>body{font-family:Segoe UI,sans-serif;margin:2rem auto;max-width:32rem;color:#1c2430}label{display:block;margin:0.8rem 0}input,textarea{width:100%%;padding:0.6rem;border:1px solid #c5ced8;border-radius:6px}button{background:#1f4b99;color:#fff;border:0;padding:0.7rem 1.1rem;border-radius:6px}</style>
                </head><body><h1>%s</h1>%s</body></html>
                """.formatted(title, title, body);
    }

    private static String escape(String value) {
        if (value == null) return "";
        return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private record Resolved(TrackingLink link, Campaign campaign, Assignment assignment) {}
}

@RestController
class PublicApi {
    private final TrackingService tracking;
    private final AssignmentRepository assignments;
    private final CampaignRepository campaigns;
    private final LeadService leads;

    PublicApi(TrackingService tracking, AssignmentRepository assignments, CampaignRepository campaigns, LeadService leads) {
        this.tracking = tracking;
        this.assignments = assignments;
        this.campaigns = campaigns;
        this.leads = leads;
    }

    @org.springframework.web.bind.annotation.PostMapping("/api/v1/public/leads")
    Map<String, String> create(@org.springframework.web.bind.annotation.RequestBody Map<String, String> body) {
        TrackingLink link = tracking.requireToken(body.get("token"));
        Assignment assignment = assignments.findById(link.getAssignmentId()).orElseThrow(ApiException::notFound);
        Campaign campaign = campaigns.findById(assignment.getCampaignId()).orElseThrow(ApiException::notFound);
        var lead = leads.createFromPublic(link, campaign, assignment.getUserId(), body.get("name"), body.get("phone"), body.get("email"), body.get("note"));
        return Map.of("id", lead.getId().toString());
    }
}
