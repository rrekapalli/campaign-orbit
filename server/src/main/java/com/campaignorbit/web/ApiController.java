package com.campaignorbit.web;

import com.campaignorbit.audit.AuditEvent;
import com.campaignorbit.audit.AuditEventRepository;
import com.campaignorbit.campaign.CampaignService;
import com.campaignorbit.campaign.CampaignStatus;
import com.campaignorbit.campaign.Channel;
import com.campaignorbit.common.ApiException;
import com.campaignorbit.common.PageResponse;
import com.campaignorbit.identity.Actor;
import com.campaignorbit.identity.Actors;
import com.campaignorbit.identity.AppUser;
import com.campaignorbit.identity.AppUserRepository;
import com.campaignorbit.identity.Role;
import com.campaignorbit.identity.SessionService;
import com.campaignorbit.identity.Team;
import com.campaignorbit.insight.InsightService;
import com.campaignorbit.lead.LeadService;
import com.campaignorbit.notify.Notification;
import com.campaignorbit.notify.NotificationRepository;
import com.campaignorbit.org.Company;
import com.campaignorbit.org.DirectoryService;
import com.campaignorbit.spend.Expense;
import com.campaignorbit.spend.ExpenseService;
import com.campaignorbit.tracking.TrackingLink;
import com.campaignorbit.tracking.TrackingLinkRepository;
import com.campaignorbit.tracking.TrackingService;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
public class ApiController {
    private final SessionService sessions;
    private final AppUserRepository users;
    private final DirectoryService directory;
    private final CampaignService campaigns;
    private final LeadService leads;
    private final ExpenseService expenses;
    private final InsightService insight;
    private final TrackingService tracking;
    private final TrackingLinkRepository linkRows;
    private final NotificationRepository notifications;
    private final AuditEventRepository auditEvents;
    private final String logoDir;

    public ApiController(
            SessionService sessions, AppUserRepository users, DirectoryService directory, CampaignService campaigns,
            LeadService leads, ExpenseService expenses, InsightService insight, TrackingService tracking,
            TrackingLinkRepository linkRows, NotificationRepository notifications, AuditEventRepository auditEvents,
            @org.springframework.beans.factory.annotation.Value("${campaign.logo-dir}") String logoDir) {
        this.sessions = sessions;
        this.users = users;
        this.directory = directory;
        this.campaigns = campaigns;
        this.leads = leads;
        this.expenses = expenses;
        this.insight = insight;
        this.tracking = tracking;
        this.linkRows = linkRows;
        this.notifications = notifications;
        this.auditEvents = auditEvents;
        this.logoDir = logoDir;
    }

    @PostMapping("/api/v1/auth/login")
    Map<String, Object> login(@RequestBody Map<String, String> body) {
        return sessions.login(body.get("email"), body.get("password"));
    }

    @PostMapping("/api/v1/auth/logout")
    void logout(@org.springframework.web.bind.annotation.RequestHeader(value = "Authorization", required = false) String header) {
        if (header != null && header.startsWith("Bearer ")) sessions.logout(header.substring(7).trim());
    }

    @GetMapping("/api/v1/auth/me")
    Map<String, Object> me() {
        Actor actor = Actors.current();
        AppUser user = users.findById(actor.id()).orElseThrow(ApiException::notFound);
        return account(user);
    }

    @PostMapping("/api/v1/auth/signup")
    Map<String, Object> signup(@org.springframework.web.bind.annotation.RequestHeader(value = "Authorization", required = false) String header) {
        if (header == null || !header.startsWith("Bearer ")) {
            throw ApiException.unauthenticated();
        }
        return account(sessions.signup(header.substring(7).trim()));
    }

    @PostMapping("/api/v1/auth/change-password")
    void changePassword(@RequestBody Map<String, String> body) {
        sessions.changePassword(Actors.current(), body.get("password"));
    }

    @PostMapping("/api/v1/auth/reset-password")
    void reset(@RequestBody Map<String, String> body) {
        sessions.resetPassword(body.get("token"), body.get("password"));
    }

    @PostMapping("/api/v1/admin/users/{id}/reset-link")
    Map<String, String> resetLink(@PathVariable UUID id) {
        if (!Actors.current().isAdmin()) throw ApiException.forbidden("Only an administrator can do that.");
        users.findById(id).orElseThrow(ApiException::notFound);
        return Map.of("url", sessions.resetLink(id));
    }

    @GetMapping("/api/v1/company")
    Company company() { return directory.company(); }

    @PutMapping("/api/v1/company")
    Company saveCompany(@RequestBody Map<String, Object> body) {
        return directory.updateCompany(Actors.current(),
                str(body, "name"), str(body, "timeZone"), str(body, "currencyCode"),
                body.get("campaignsRequireApproval") == null ? null : Boolean.valueOf(body.get("campaignsRequireApproval").toString()),
                str(body, "defaultFormHeading"));
    }

    @PostMapping(value = "/api/v1/company/logo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    Map<String, String> logo(@org.springframework.web.bind.annotation.RequestPart("file") org.springframework.web.multipart.MultipartFile file) throws Exception {
        Actor actor = Actors.current();
        Path dir = Path.of(logoDir);
        Files.createDirectories(dir);
        String name = "logo-" + UUID.randomUUID() + ".img";
        Path target = dir.resolve(name);
        file.transferTo(target);
        directory.setLogo(actor, target.toString());
        return Map.of("path", "/api/v1/company/logo");
    }

    @GetMapping("/api/v1/users")
    List<AppUser> users() {
        if (!Actors.current().isAdmin()) throw ApiException.forbidden("Only an administrator can do that.");
        return users.findAll();
    }

    @PostMapping("/api/v1/users")
    AppUser createUser(@RequestBody Map<String, String> body) {
        return directory.createUser(Actors.current(), body.get("name"), body.get("email"),
                Role.valueOf(body.get("role")), uuid(body.get("teamId")), body.get("territoryLabel"), body.get("password"));
    }

    @PatchMapping("/api/v1/users/{id}")
    AppUser patchUser(@PathVariable UUID id, @RequestBody Map<String, String> body) {
        return directory.patchUser(Actors.current(), id, body.get("name"),
                body.get("role") == null ? null : Role.valueOf(body.get("role")),
                uuid(body.get("teamId")), body.get("territoryLabel"), body.get("status"));
    }

    @PostMapping("/api/v1/users/{id}/revoke-sessions")
    void revokeSessions(@PathVariable UUID id) {
        if (!Actors.current().isAdmin()) throw ApiException.forbidden("Only an administrator can do that.");
        sessions.revokeUser(id);
    }

    @GetMapping("/api/v1/teams")
    List<Team> teams() { return directory.teams(); }

    @PostMapping("/api/v1/teams")
    Team createTeam(@RequestBody Map<String, String> body) { return directory.createTeam(Actors.current(), body.get("name")); }

    @PatchMapping("/api/v1/teams/{id}")
    Team patchTeam(@PathVariable UUID id, @RequestBody Map<String, String> body) { return directory.renameTeam(Actors.current(), id, body.get("name")); }

    @DeleteMapping("/api/v1/teams/{id}")
    void deleteTeam(@PathVariable UUID id) { directory.deleteTeam(Actors.current(), id); }

    @GetMapping("/api/v1/channels")
    List<Channel> channels() { return directory.channels(Actors.current().isAdmin()); }

    @PostMapping("/api/v1/channels")
    Channel createChannel(@RequestBody Map<String, String> body) { return directory.addChannel(Actors.current(), body.get("name")); }

    @PatchMapping("/api/v1/channels/{id}")
    Channel patchChannel(@PathVariable UUID id, @RequestBody Map<String, Object> body) {
        return directory.patchChannel(Actors.current(), id, str(body, "name"),
                body.get("retired") == null ? null : Boolean.valueOf(body.get("retired").toString()));
    }

    @GetMapping("/api/v1/campaigns")
    PageResponse<Map<String, Object>> campaigns(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return campaigns.list(Actors.current(), status, q, page, Math.min(size, 100));
    }

    @PostMapping("/api/v1/campaigns")
    Map<String, Object> createCampaign(@RequestBody CampaignService.CampaignRequest body) {
        return campaigns.create(Actors.current(), body);
    }

    @GetMapping("/api/v1/campaigns/{id}")
    Map<String, Object> campaign(@PathVariable UUID id) { return campaigns.get(Actors.current(), id); }

    @PatchMapping("/api/v1/campaigns/{id}")
    Map<String, Object> patchCampaign(@PathVariable UUID id, @RequestBody CampaignService.CampaignRequest body) {
        return campaigns.update(Actors.current(), id, body);
    }

    @PostMapping("/api/v1/campaigns/{id}/status")
    Map<String, Object> status(@PathVariable UUID id, @RequestBody Map<String, String> body) {
        return campaigns.changeStatus(Actors.current(), id, CampaignStatus.valueOf(body.get("status")), body.get("comment"));
    }

    @GetMapping("/api/v1/campaigns/{id}/activities")
    Object activities(@PathVariable UUID id) { return campaigns.get(Actors.current(), id).get("activities"); }

    @PostMapping("/api/v1/campaigns/{id}/activities")
    Map<String, Object> addActivity(@PathVariable UUID id, @RequestBody CampaignService.ActivityRequest body) {
        return campaigns.addActivity(Actors.current(), id, body);
    }

    @PatchMapping("/api/v1/activities/{id}")
    Map<String, Object> patchActivity(@PathVariable UUID id, @RequestBody CampaignService.ActivityPatch body) {
        return campaigns.patchActivity(Actors.current(), id, body);
    }

    @PostMapping("/api/v1/campaigns/{id}/assignments")
    Map<String, Object> assign(@PathVariable UUID id, @RequestBody Map<String, String> body) {
        return campaigns.assignUser(Actors.current(), id, UUID.fromString(body.get("userId")));
    }

    @PostMapping("/api/v1/assignments/{id}/revoke")
    void revoke(@PathVariable UUID id) { campaigns.revoke(Actors.current(), id); }

    @GetMapping("/api/v1/campaigns/{id}/links")
    List<Map<String, Object>> links(@PathVariable UUID id) {
        Actor actor = Actors.current();
        Map<String, Object> detail = campaigns.get(actor, id);
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> rows = (List<Map<String, Object>>) detail.get("assignments");
        if (actor.role() == Role.CONTRIBUTOR) {
            return rows.stream().filter(row -> actor.id().equals(row.get("userId"))).toList();
        }
        return rows;
    }

    @GetMapping("/api/v1/links/{id}/qr")
    ResponseEntity<byte[]> qr(@PathVariable UUID id) {
        Actor actor = Actors.current();
        TrackingLink link = linkRows.findById(id).orElseThrow(ApiException::notFound);
        byte[] png = tracking.qr(link);
        return ResponseEntity.ok().header(HttpHeaders.CONTENT_TYPE, MediaType.IMAGE_PNG_VALUE).body(png);
    }

    @GetMapping("/api/v1/leads")
    PageResponse<Map<String, Object>> leadList(
            @RequestParam(required = false) UUID campaignId,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) UUID ownerId,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Instant from,
            @RequestParam(required = false) Instant to,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return leads.list(Actors.current(), campaignId, status, ownerId, q, from, to, page, Math.min(size, 100));
    }

    @PostMapping("/api/v1/leads")
    Map<String, Object> createLead(@RequestBody LeadService.LeadRequest body) {
        return leads.create(Actors.current(), body);
    }

    @GetMapping("/api/v1/leads/{id}")
    Map<String, Object> lead(@PathVariable UUID id) { return leads.get(Actors.current(), id); }

    @PatchMapping("/api/v1/leads/{id}")
    Map<String, Object> patchLead(@PathVariable UUID id, @RequestBody LeadService.LeadRequest body) {
        return leads.patch(Actors.current(), id, body);
    }

    @GetMapping(value = "/api/v1/leads/export", produces = "text/csv")
    String export(@RequestParam(required = false) UUID campaignId) {
        return leads.csv(Actors.current(), campaignId);
    }

    @GetMapping("/api/v1/campaigns/{id}/expenses")
    List<Expense> expenseList(@PathVariable UUID id) { return expenses.list(Actors.current(), id); }

    @PostMapping("/api/v1/campaigns/{id}/expenses")
    Expense addExpense(@PathVariable UUID id, @RequestBody Map<String, String> body) {
        return expenses.create(Actors.current(), id, LocalDate.parse(body.get("spentOn")),
                new BigDecimal(body.get("amount")), body.get("category"), body.get("note"));
    }

    @PatchMapping("/api/v1/expenses/{id}")
    Expense patchExpense(@PathVariable UUID id, @RequestBody Map<String, String> body) {
        return expenses.update(Actors.current(), id,
                body.get("spentOn") == null ? null : LocalDate.parse(body.get("spentOn")),
                body.get("amount") == null ? null : new BigDecimal(body.get("amount")),
                body.get("category"), body.get("note"));
    }

    @DeleteMapping("/api/v1/expenses/{id}")
    void deleteExpense(@PathVariable UUID id) { expenses.delete(Actors.current(), id); }

    @GetMapping("/api/v1/dashboard")
    Map<String, Object> dashboard(
            @RequestParam(required = false) LocalDate from,
            @RequestParam(required = false) LocalDate to,
            @RequestParam(required = false) UUID campaignId) {
        return insight.dashboard(Actors.current(), from, to, campaignId);
    }

    @GetMapping("/api/v1/notifications")
    List<Notification> notes() {
        return notifications.findTop50ByUserIdOrderByCreatedAtDesc(Actors.current().id());
    }

    @PostMapping("/api/v1/notifications/{id}/read")
    void readOne(@PathVariable UUID id) {
        Notification note = notifications.findById(id).orElseThrow(ApiException::notFound);
        if (!note.getUserId().equals(Actors.current().id())) throw ApiException.notFound();
        note.setReadAt(Instant.now());
    }

    @PostMapping("/api/v1/notifications/read-all")
    void readAll() {
        notifications.findByUserIdAndReadAtIsNull(Actors.current().id()).forEach(note -> note.setReadAt(Instant.now()));
    }

    @GetMapping("/api/v1/audit")
    PageResponse<AuditEvent> audit(
            @RequestParam(required = false) String entityType,
            @RequestParam(required = false) UUID entityId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        Actor actor = Actors.current();
        if (actor.role() != Role.ADMIN && actor.role() != Role.VIEWER) {
            throw ApiException.forbidden("You cannot read the audit log.");
        }
        Specification<AuditEvent> spec = (root, query, cb) -> {
            List<Predicate> parts = new ArrayList<>();
            if (entityType != null) parts.add(cb.equal(root.get("entityType"), entityType));
            if (entityId != null) parts.add(cb.equal(root.get("entityId"), entityId));
            return cb.and(parts.toArray(Predicate[]::new));
        };
        var result = auditEvents.findAll(spec, PageRequest.of(page, Math.min(size, 100), Sort.by(Sort.Direction.DESC, "at")));
        return new PageResponse<>(result.getContent(), page, size, result.getTotalElements());
    }

    private Map<String, Object> account(AppUser user) {
        Map<String, Object> body = new java.util.HashMap<>(sessions.me(user));
        Company company = directory.company();
        body.put("companyName", company.getName());
        body.put("timeZone", company.getTimeZone());
        body.put("currency", company.getCurrencyCode());
        return body;
    }

    private static String str(Map<String, Object> body, String key) {
        Object value = body.get(key);
        return value == null ? null : value.toString();
    }

    private static UUID uuid(String value) {
        return value == null || value.isBlank() ? null : UUID.fromString(value);
    }
}
