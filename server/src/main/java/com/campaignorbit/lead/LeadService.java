package com.campaignorbit.lead;

import com.campaignorbit.audit.AuditLog;
import com.campaignorbit.campaign.AssignmentRepository;
import com.campaignorbit.campaign.Campaign;
import com.campaignorbit.campaign.CampaignRepository;
import com.campaignorbit.campaign.CampaignService;
import com.campaignorbit.campaign.CampaignStatus;
import com.campaignorbit.common.ApiException;
import com.campaignorbit.common.PageResponse;
import com.campaignorbit.identity.Actor;
import com.campaignorbit.identity.Role;
import com.campaignorbit.identity.SessionService;
import com.campaignorbit.notify.Notifier;
import com.campaignorbit.tracking.TrackingLink;
import com.campaignorbit.tracking.TrackingLinkRepository;
import com.campaignorbit.tracking.TrackingService;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class LeadService {
    private static final Set<String> CLOSED = Set.of("WON", "LOST");
    private final LeadRepository leads;
    private final CampaignRepository campaigns;
    private final CampaignService campaignService;
    private final AssignmentRepository assignments;
    private final TrackingLinkRepository links;
    private final TrackingService tracking;
    private final Notifier notifier;
    private final AuditLog audit;

    public LeadService(
            LeadRepository leads,
            CampaignRepository campaigns,
            CampaignService campaignService,
            AssignmentRepository assignments,
            TrackingLinkRepository links,
            TrackingService tracking,
            Notifier notifier,
            AuditLog audit) {
        this.leads = leads;
        this.campaigns = campaigns;
        this.campaignService = campaignService;
        this.assignments = assignments;
        this.links = links;
        this.tracking = tracking;
        this.notifier = notifier;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public PageResponse<Map<String, Object>> list(Actor actor, UUID campaignId, String status, UUID ownerId, String q,
                                                   Instant from, Instant to, int page, int size) {
        UUID forcedOwner = actor.role() == Role.CONTRIBUTOR ? actor.id() : ownerId;
        Specification<Lead> spec = (root, query, cb) -> {
            List<Predicate> parts = new ArrayList<>();
            if (campaignId != null) parts.add(cb.equal(root.get("campaignId"), campaignId));
            if (status != null && !status.isBlank()) parts.add(cb.equal(root.get("status"), status));
            if (forcedOwner != null) parts.add(cb.equal(root.get("ownerUserId"), forcedOwner));
            if (from != null) parts.add(cb.greaterThanOrEqualTo(root.get("createdAt"), from));
            if (to != null) parts.add(cb.lessThan(root.get("createdAt"), to));
            if (q != null && !q.isBlank()) {
                String like = "%" + q.toLowerCase() + "%";
                parts.add(cb.or(
                        cb.like(cb.lower(root.get("name")), like),
                        cb.like(cb.lower(root.get("email")), like),
                        cb.like(root.get("phone"), "%" + q.trim() + "%")));
            }
            return cb.and(parts.toArray(Predicate[]::new));
        };
        var result = leads.findAll(spec, PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt")));
        return new PageResponse<>(result.map(lead -> view(lead, duplicate(lead))).toList(), page, size, result.getTotalElements());
    }

    @Transactional(readOnly = true)
    public Map<String, Object> get(Actor actor, UUID id) {
        Lead lead = visible(actor, id);
        return view(lead, duplicate(lead));
    }

    @Transactional
    public Map<String, Object> create(Actor actor, LeadRequest body) {
        Campaign campaign = campaignService.visible(actor, body.campaignId());
        if (campaign.getStatus() != CampaignStatus.ACTIVE) {
            throw ApiException.conflict("Leads are accepted only while the campaign is active.");
        }
        if (actor.role() == Role.CONTRIBUTOR
                && !assignments.existsByCampaignIdAndUserIdAndStatus(campaign.getId(), actor.id(), "ACTIVE")) {
            throw ApiException.forbidden("You are not assigned to this campaign.");
        }
        Lead lead = new Lead();
        lead.setCampaignId(campaign.getId());
        lead.setCapturedByUserId(actor.id());
        UUID owner = actor.role() == Role.CONTRIBUTOR || body.ownerUserId() == null ? actor.id() : body.ownerUserId();
        lead.setOwnerUserId(owner);
        apply(actor, lead, body, true);
        TrackingLink link = assignments.findByCampaignIdAndUserId(campaign.getId(), lead.getOwnerUserId())
                .flatMap(a -> links.findFirstByAssignmentIdAndStatus(a.getId(), "LIVE"))
                .orElse(null);
        if (link != null) {
            lead.setTrackingLinkId(link.getId());
        }
        leads.save(lead);
        audit.record(actor.id(), "LEAD_CREATED", "LEAD", lead.getId(), Map.of("status", lead.getStatus()));
        return view(lead, duplicate(lead));
    }

    @Transactional
    public Lead createFromPublic(TrackingLink link, Campaign campaign, UUID ownerId, String name, String phone, String email, String note) {
        if (campaign.getStatus() != CampaignStatus.ACTIVE || !link.isLive()) {
            throw ApiException.conflict("This offer is not accepting leads.");
        }
        Lead lead = new Lead();
        lead.setCampaignId(campaign.getId());
        lead.setTrackingLinkId(link.getId());
        lead.setOwnerUserId(ownerId);
        lead.setName(required(name));
        lead.setPhone(blank(phone));
        lead.setEmail(blank(email) == null ? null : SessionService.normalize(email));
        lead.setNote(note);
        lead.setStatus("NEW");
        requireContact(lead.getPhone(), lead.getEmail());
        leads.save(lead);
        notifier.notify(ownerId, "New lead from your link: " + lead.getName(), "/leads/" + lead.getId());
        audit.record(null, "LEAD_PUBLIC", "LEAD", lead.getId(), Map.of("token", link.getToken()));
        return lead;
    }

    @Transactional
    public Map<String, Object> patch(Actor actor, UUID id, LeadRequest body) {
        Lead lead = visible(actor, id);
        boolean contributor = actor.role() == Role.CONTRIBUTOR;
        if (contributor && !actor.id().equals(lead.getOwnerUserId())) {
            throw ApiException.notFound();
        }
        BigDecimal previous = lead.getWonAmount();
        String previousStatus = lead.getStatus();
        UUID previousOwner = lead.getOwnerUserId();
        if (contributor && body.ownerUserId() != null && !body.ownerUserId().equals(lead.getOwnerUserId())) {
            throw ApiException.forbidden("You cannot reassign a lead.");
        }
        apply(actor, lead, body, false);
        if (body.wonAmount() != null && previous != null && previous.compareTo(lead.getWonAmount()) != 0) {
            audit.record(actor.id(), "LEAD_WON_AMOUNT_CHANGED", "LEAD", lead.getId(),
                    Map.of("from", previous.toPlainString(), "to", lead.getWonAmount().toPlainString()));
        }
        if (!previousStatus.equals(lead.getStatus()) || !previousOwner.equals(lead.getOwnerUserId())) {
            audit.record(actor.id(), "LEAD_UPDATED", "LEAD", lead.getId(),
                    Map.of("status", lead.getStatus(), "owner", lead.getOwnerUserId().toString()));
        }
        return view(lead, duplicate(lead));
    }

    @Transactional(readOnly = true)
    public String csv(Actor actor, UUID campaignId) {
        PageResponse<Map<String, Object>> page = list(actor, campaignId, null, null, null, null, null, 0, 100);
        StringBuilder out = new StringBuilder("name,phone,email,status,campaignId,ownerUserId,wonAmount,wonOn\n");
        for (Map<String, Object> row : page.items()) {
            out.append(csv(row.get("name"))).append(',')
                    .append(csv(row.get("phone"))).append(',')
                    .append(csv(row.get("email"))).append(',')
                    .append(row.get("status")).append(',')
                    .append(row.get("campaignId")).append(',')
                    .append(row.get("ownerUserId")).append(',')
                    .append(row.get("wonAmount") == null ? "" : row.get("wonAmount")).append(',')
                    .append(row.get("wonOn") == null ? "" : row.get("wonOn")).append('\n');
        }
        return out.toString();
    }

    private void apply(Actor actor, Lead lead, LeadRequest body, boolean creating) {
        if (creating || body.name() != null) lead.setName(required(body.name() == null ? lead.getName() : body.name()));
        if (body.phone() != null) lead.setPhone(blank(body.phone()));
        if (body.email() != null) lead.setEmail(blank(body.email()) == null ? null : SessionService.normalize(body.email()));
        if (body.note() != null) lead.setNote(body.note());
        if (body.externalRef() != null) lead.setExternalRef(body.externalRef());
        if (body.lostReason() != null) lead.setLostReason(body.lostReason());
        if (!creating && actor.manages() && body.ownerUserId() != null) {
            lead.setOwnerUserId(body.ownerUserId());
        }
        String status = body.status() == null ? lead.getStatus() : body.status();
        if (status != null) lead.setStatus(status);
        if ("WON".equals(lead.getStatus())) {
            BigDecimal amount = body.wonAmount() != null ? body.wonAmount() : lead.getWonAmount();
            if (amount == null) throw ApiException.validation("A won lead needs an amount.");
            lead.setWonAmount(amount);
            lead.setWonOn(body.wonOn() != null ? body.wonOn() : (lead.getWonOn() == null ? LocalDate.now(ZoneOffset.UTC) : lead.getWonOn()));
        }
        requireContact(lead.getPhone(), lead.getEmail());
    }

    private Lead visible(Actor actor, UUID id) {
        Lead lead = leads.findById(id).orElseThrow(ApiException::notFound);
        if (actor.role() == Role.CONTRIBUTOR && !actor.id().equals(lead.getOwnerUserId())) {
            throw ApiException.notFound();
        }
        return lead;
    }

    private boolean duplicate(Lead lead) {
        if (lead.getEmail() != null && leads.existsByCampaignIdAndEmailIgnoreCaseAndStatusNotIn(lead.getCampaignId(), lead.getEmail(), CLOSED)) {
            return true;
        }
        return lead.getPhone() != null && leads.existsByCampaignIdAndPhoneAndStatusNotIn(lead.getCampaignId(), lead.getPhone(), CLOSED);
    }

    private Map<String, Object> view(Lead lead, boolean duplicate) {
        Map<String, Object> row = new HashMap<>();
        row.put("id", lead.getId());
        row.put("campaignId", lead.getCampaignId());
        row.put("trackingLinkId", lead.getTrackingLinkId());
        row.put("capturedByUserId", lead.getCapturedByUserId());
        row.put("ownerUserId", lead.getOwnerUserId());
        row.put("name", lead.getName());
        row.put("phone", lead.getPhone());
        row.put("email", lead.getEmail());
        row.put("note", lead.getNote());
        row.put("status", lead.getStatus());
        row.put("wonAmount", lead.getWonAmount());
        row.put("wonOn", lead.getWonOn());
        row.put("externalRef", lead.getExternalRef());
        row.put("lostReason", lead.getLostReason());
        row.put("createdAt", lead.getCreatedAt());
        row.put("possibleDuplicate", duplicate);
        return row;
    }

    private static void requireContact(String phone, String email) {
        if ((phone == null || phone.isBlank()) && (email == null || email.isBlank())) {
            throw ApiException.validation("Enter a phone number or an email.");
        }
    }

    private static String required(String value) {
        if (value == null || value.isBlank()) throw ApiException.validation("Name is required.");
        return value.trim();
    }

    private static String blank(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private static String csv(Object value) {
        if (value == null) return "";
        String text = String.valueOf(value).replace("\"", "\"\"");
        return "\"" + text + "\"";
    }

    public record LeadRequest(
            UUID campaignId, String name, String phone, String email, String note, String status,
            UUID ownerUserId, BigDecimal wonAmount, LocalDate wonOn, String externalRef, String lostReason) {}
}
