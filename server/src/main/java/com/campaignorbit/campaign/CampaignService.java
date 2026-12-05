package com.campaignorbit.campaign;

import com.campaignorbit.audit.AuditLog;
import com.campaignorbit.common.ApiException;
import com.campaignorbit.common.PageResponse;
import com.campaignorbit.identity.Actor;
import com.campaignorbit.identity.AppUser;
import com.campaignorbit.identity.AppUserRepository;
import com.campaignorbit.identity.Role;
import com.campaignorbit.notify.Notifier;
import com.campaignorbit.org.CompanyRepository;
import com.campaignorbit.spend.ExpenseRepository;
import com.campaignorbit.tracking.TrackingLink;
import com.campaignorbit.tracking.TrackingService;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class CampaignService {
    private final CampaignRepository campaigns;
    private final ActivityRepository activities;
    private final AssignmentRepository assignments;
    private final AppUserRepository users;
    private final CompanyRepository companies;
    private final ExpenseRepository expenses;
    private final TrackingService tracking;
    private final Notifier notifier;
    private final AuditLog audit;

    public CampaignService(
            CampaignRepository campaigns,
            ActivityRepository activities,
            AssignmentRepository assignments,
            AppUserRepository users,
            CompanyRepository companies,
            ExpenseRepository expenses,
            TrackingService tracking,
            Notifier notifier,
            AuditLog audit) {
        this.campaigns = campaigns;
        this.activities = activities;
        this.assignments = assignments;
        this.users = users;
        this.companies = companies;
        this.expenses = expenses;
        this.tracking = tracking;
        this.notifier = notifier;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public PageResponse<Map<String, Object>> list(Actor actor, String status, String q, int page, int size) {
        Specification<Campaign> spec = (root, query, cb) -> {
            List<Predicate> parts = new ArrayList<>();
            if (status != null && !status.isBlank()) {
                parts.add(cb.equal(root.get("status"), CampaignStatus.valueOf(status)));
            }
            if (q != null && !q.isBlank()) {
                String like = "%" + q.toLowerCase() + "%";
                parts.add(cb.or(
                        cb.like(cb.lower(root.get("title")), like),
                        cb.like(cb.lower(root.get("code")), like)));
            }
            if (actor.role() == Role.CONTRIBUTOR) {
                List<UUID> ids = assignments.findByUserIdAndStatus(actor.id(), "ACTIVE").stream()
                        .map(Assignment::getCampaignId).toList();
                if (ids.isEmpty()) {
                    parts.add(cb.disjunction());
                } else {
                    parts.add(root.get("id").in(ids));
                }
            }
            return cb.and(parts.toArray(Predicate[]::new));
        };
        var result = campaigns.findAll(spec, PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "updatedAt")));
        return new PageResponse<>(result.map(this::summary).toList(), page, size, result.getTotalElements());
    }

    @Transactional
    public Map<String, Object> create(Actor actor, CampaignRequest body) {
        requireManager(actor);
        validateDates(body.startsOn(), body.endsOn());
        if (campaigns.existsByCodeIgnoreCase(body.code().trim())) {
            throw ApiException.conflict("That campaign code is already used.");
        }
        AppUser owner = requireActiveUser(body.ownerUserId() == null ? actor.id() : body.ownerUserId());
        Campaign campaign = new Campaign();
        apply(campaign, body, true);
        campaign.setOwnerUserId(owner.getId());
        campaign.setCreatedBy(actor.id());
        campaign.setStatus(CampaignStatus.DRAFT);
        campaigns.save(campaign);
        audit.record(actor.id(), "CAMPAIGN_CREATED", "CAMPAIGN", campaign.getId(), Map.of("code", campaign.getCode()));
        return detail(campaign);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> get(Actor actor, UUID id) {
        return detail(visible(actor, id));
    }

    @Transactional
    public Map<String, Object> update(Actor actor, UUID id, CampaignRequest body) {
        requireManager(actor);
        Campaign campaign = campaigns.findById(id).orElseThrow(ApiException::notFound);
        if (campaign.isClosed()) {
            throw ApiException.conflict("A closed campaign cannot be edited.");
        }
        boolean draft = campaign.getStatus() == CampaignStatus.DRAFT;
        if (!draft && body.code() != null && !body.code().equalsIgnoreCase(campaign.getCode())) {
            throw ApiException.conflict("The campaign code is locked after draft.");
        }
        if (body.code() != null && !body.code().equalsIgnoreCase(campaign.getCode())
                && campaigns.existsByCodeIgnoreCase(body.code().trim())) {
            throw ApiException.conflict("That campaign code is already used.");
        }
        validateDates(body.startsOn() == null ? campaign.getStartsOn() : body.startsOn(),
                body.endsOn() == null ? campaign.getEndsOn() : body.endsOn());
        apply(campaign, body, draft);
        return detail(campaign);
    }

    @Transactional
    public Map<String, Object> changeStatus(Actor actor, UUID id, CampaignStatus to, String comment) {
        Campaign campaign = campaigns.findById(id).orElseThrow(ApiException::notFound);
        boolean approval = companies.findAll().stream().findFirst().map(c -> c.isCampaignsRequireApproval()).orElse(false);
        CampaignWorkflow.assertTransition(
                campaign.getStatus(), to, approval, campaign.getCreatedBy().equals(actor.id()), actor.role());
        CampaignStatus from = campaign.getStatus();
        campaign.setStatus(to);
        if (to == CampaignStatus.ACTIVE) {
            tracking.issueForActiveCampaign(campaign);
        }
        audit.record(actor.id(), "CAMPAIGN_STATUS", "CAMPAIGN", campaign.getId(),
                Map.of("from", from.name(), "to", to.name(), "comment", comment == null ? "" : comment));
        if (from == CampaignStatus.DRAFT && (to == CampaignStatus.ACTIVE || comment != null)) {
            notifier.notify(campaign.getCreatedBy(), "Campaign " + campaign.getCode() + " is " + to.name().toLowerCase(),
                    "/campaigns/" + campaign.getId());
        }
        return detail(campaign);
    }

    @Transactional
    public Map<String, Object> addActivity(Actor actor, UUID campaignId, ActivityRequest body) {
        requireManager(actor);
        Campaign campaign = open(campaignId);
        AppUser assignee = requireActiveUser(body.assigneeUserId());
        Activity activity = new Activity();
        activity.setCampaignId(campaign.getId());
        activity.setTitle(required(body.title(), "Title"));
        activity.setNotes(body.notes());
        activity.setChannelId(body.channelId());
        activity.setAssigneeUserId(assignee.getId());
        activity.setDueOn(body.dueOn());
        activity.setStatus("TODO");
        activities.save(activity);
        assign(actor, campaign, assignee.getId(), false);
        notifier.notify(assignee.getId(), "Activity assigned: " + activity.getTitle(), "/campaigns/" + campaign.getId());
        return activityView(activity);
    }

    @Transactional
    public Map<String, Object> patchActivity(Actor actor, UUID id, ActivityPatch body) {
        Activity activity = activities.findById(id).orElseThrow(ApiException::notFound);
        boolean own = actor.id().equals(activity.getAssigneeUserId());
        if (actor.role() == Role.CONTRIBUTOR) {
            if (!own) {
                throw ApiException.notFound();
            }
            if (body.status() != null) {
                activity.setStatus(body.status());
            }
            if (body.completionNote() != null) {
                activity.setCompletionNote(body.completionNote());
            }
            return activityView(activity);
        }
        requireManager(actor);
        if (body.title() != null) activity.setTitle(body.title());
        if (body.notes() != null) activity.setNotes(body.notes());
        if (body.channelId() != null) activity.setChannelId(body.channelId());
        if (body.dueOn() != null) activity.setDueOn(body.dueOn());
        if (body.status() != null) activity.setStatus(body.status());
        if (body.completionNote() != null) activity.setCompletionNote(body.completionNote());
        if (body.assigneeUserId() != null) {
            requireActiveUser(body.assigneeUserId());
            activity.setAssigneeUserId(body.assigneeUserId());
            assign(actor, campaigns.findById(activity.getCampaignId()).orElseThrow(), body.assigneeUserId(), true);
        }
        return activityView(activity);
    }

    @Transactional
    public Map<String, Object> assignUser(Actor actor, UUID campaignId, UUID userId) {
        requireManager(actor);
        Campaign campaign = open(campaignId);
        requireActiveUser(userId);
        assign(actor, campaign, userId, true);
        return detail(campaign);
    }

    @Transactional
    public void revoke(Actor actor, UUID assignmentId) {
        requireManager(actor);
        Assignment assignment = assignments.findById(assignmentId).orElseThrow(ApiException::notFound);
        tracking.revokeAssignment(assignment);
        audit.record(actor.id(), "LINK_REVOKED", "ASSIGNMENT", assignment.getId(), Map.of());
    }

    public Campaign visible(Actor actor, UUID id) {
        Campaign campaign = campaigns.findById(id).orElseThrow(ApiException::notFound);
        if (actor.role() == Role.CONTRIBUTOR
                && !assignments.existsByCampaignIdAndUserIdAndStatus(id, actor.id(), "ACTIVE")) {
            throw ApiException.notFound();
        }
        return campaign;
    }

    private void assign(Actor actor, Campaign campaign, UUID userId, boolean notify) {
        Assignment assignment = assignments.findByCampaignIdAndUserId(campaign.getId(), userId).orElseGet(() -> {
            Assignment created = new Assignment();
            created.setCampaignId(campaign.getId());
            created.setUserId(userId);
            created.setStatus("ACTIVE");
            return assignments.save(created);
        });
        if (!assignment.isActive()) {
            assignment.setStatus("ACTIVE");
        }
        if (campaign.getStatus() == CampaignStatus.ACTIVE) {
            tracking.ensureLive(assignment);
        }
        if (notify) {
            notifier.notify(userId, "You were assigned to " + campaign.getTitle(), "/campaigns/" + campaign.getId());
        }
    }

    private Campaign open(UUID id) {
        Campaign campaign = campaigns.findById(id).orElseThrow(ApiException::notFound);
        if (campaign.getStatus() == CampaignStatus.COMPLETED || campaign.getStatus() == CampaignStatus.CANCELLED) {
            throw ApiException.conflict("This campaign is closed.");
        }
        return campaign;
    }

    private void apply(Campaign campaign, CampaignRequest body, boolean codeEditable) {
        if (codeEditable && body.code() != null) {
            campaign.setCode(body.code().trim());
        }
        if (body.title() != null) campaign.setTitle(required(body.title(), "Title"));
        if (body.objective() != null) campaign.setObjective(body.objective());
        if (body.offerTitle() != null) campaign.setOfferTitle(body.offerTitle());
        if (body.offerText() != null) campaign.setOfferText(body.offerText());
        if (body.audienceNote() != null) campaign.setAudienceNote(body.audienceNote());
        if (body.geographyNote() != null) campaign.setGeographyNote(body.geographyNote());
        if (body.channelId() != null) campaign.setChannelId(body.channelId());
        if (body.startsOn() != null) campaign.setStartsOn(body.startsOn());
        if (body.endsOn() != null) campaign.setEndsOn(body.endsOn());
        if (body.budgetAmount() != null) campaign.setBudgetAmount(body.budgetAmount());
        if (body.destinationType() != null) campaign.setDestinationType(body.destinationType());
        if (body.externalUrl() != null) campaign.setExternalUrl(body.externalUrl());
        if (body.ownerUserId() != null) campaign.setOwnerUserId(requireActiveUser(body.ownerUserId()).getId());
        if ("EXTERNAL".equals(campaign.getDestinationType())
                && (campaign.getExternalUrl() == null || !campaign.getExternalUrl().startsWith("https://"))) {
            throw ApiException.validation("An external destination must be an https URL.");
        }
    }

    private Map<String, Object> summary(Campaign campaign) {
        Map<String, Object> row = new HashMap<>();
        row.put("id", campaign.getId());
        row.put("code", campaign.getCode());
        row.put("title", campaign.getTitle());
        row.put("status", campaign.getStatus().name());
        row.put("startsOn", campaign.getStartsOn());
        row.put("endsOn", campaign.getEndsOn());
        row.put("budgetAmount", campaign.getBudgetAmount());
        row.put("ownerUserId", campaign.getOwnerUserId());
        return row;
    }

    public Map<String, Object> detail(Campaign campaign) {
        Map<String, Object> row = summary(campaign);
        row.put("objective", campaign.getObjective());
        row.put("offerTitle", campaign.getOfferTitle());
        row.put("offerText", campaign.getOfferText());
        row.put("audienceNote", campaign.getAudienceNote());
        row.put("geographyNote", campaign.getGeographyNote());
        row.put("channelId", campaign.getChannelId());
        row.put("destinationType", campaign.getDestinationType());
        row.put("externalUrl", campaign.getExternalUrl());
        row.put("createdBy", campaign.getCreatedBy());
        BigDecimal spent = expenses.sumByCampaign(campaign.getId());
        row.put("expenseTotal", spent);
        row.put("remaining", campaign.getBudgetAmount().subtract(spent));
        row.put("activities", activities.findByCampaignIdOrderByDueOnAsc(campaign.getId()).stream().map(this::activityView).toList());
        row.put("assignments", assignments.findByCampaignId(campaign.getId()).stream().map(a -> {
            TrackingLink live = tracking.linksFor(a.getId()).stream().filter(TrackingLink::isLive).findFirst().orElse(null);
            Map<String, Object> view = new HashMap<>();
            view.put("id", a.getId());
            view.put("userId", a.getUserId());
            view.put("status", a.getStatus());
            view.put("linkId", live == null ? null : live.getId());
            view.put("url", live == null ? null : tracking.url(live));
            return view;
        }).toList());
        return row;
    }

    private Map<String, Object> activityView(Activity activity) {
        Map<String, Object> row = new HashMap<>();
        row.put("id", activity.getId());
        row.put("campaignId", activity.getCampaignId());
        row.put("title", activity.getTitle());
        row.put("notes", activity.getNotes());
        row.put("channelId", activity.getChannelId());
        row.put("assigneeUserId", activity.getAssigneeUserId());
        row.put("dueOn", activity.getDueOn());
        row.put("status", activity.getStatus());
        row.put("completionNote", activity.getCompletionNote());
        return row;
    }

    private AppUser requireActiveUser(UUID id) {
        AppUser user = users.findById(id).orElseThrow(() -> ApiException.validation("Choose an active user."));
        if (!user.isActive()) {
            throw ApiException.validation("That user is disabled.");
        }
        return user;
    }

    private static void requireManager(Actor actor) {
        if (!actor.manages()) {
            throw ApiException.forbidden("You cannot change campaigns.");
        }
    }

    private static void validateDates(LocalDate start, LocalDate end) {
        if (start != null && end != null && end.isBefore(start)) {
            throw ApiException.validation("End date is before the start date.");
        }
    }

    private static String required(String value, String label) {
        if (value == null || value.isBlank()) {
            throw ApiException.validation(label + " is required.");
        }
        return value.trim();
    }

    public record CampaignRequest(
            String code, String title, String objective, String offerTitle, String offerText,
            String audienceNote, String geographyNote, UUID channelId, LocalDate startsOn, LocalDate endsOn,
            BigDecimal budgetAmount, String destinationType, String externalUrl, UUID ownerUserId) {}

    public record ActivityRequest(String title, String notes, UUID channelId, UUID assigneeUserId, LocalDate dueOn) {}

    public record ActivityPatch(String title, String notes, UUID channelId, UUID assigneeUserId, LocalDate dueOn,
                                 String status, String completionNote) {}
}
