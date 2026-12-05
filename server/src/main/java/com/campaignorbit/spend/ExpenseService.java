package com.campaignorbit.spend;

import com.campaignorbit.audit.AuditLog;
import com.campaignorbit.campaign.Campaign;
import com.campaignorbit.campaign.CampaignRepository;
import com.campaignorbit.campaign.CampaignStatus;
import com.campaignorbit.common.ApiException;
import com.campaignorbit.identity.Actor;
import com.campaignorbit.identity.Role;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class ExpenseService {
    private static final Set<String> CATEGORIES = Set.of("ADS", "PRINT", "EVENT", "TRAVEL", "INCENTIVE", "OTHER");
    private final ExpenseRepository expenses;
    private final CampaignRepository campaigns;
    private final AuditLog audit;

    public ExpenseService(ExpenseRepository expenses, CampaignRepository campaigns, AuditLog audit) {
        this.expenses = expenses;
        this.campaigns = campaigns;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public java.util.List<Expense> list(Actor actor, UUID campaignId) {
        requireReader(actor);
        campaigns.findById(campaignId).orElseThrow(ApiException::notFound);
        return expenses.findByCampaignIdOrderBySpentOnDesc(campaignId);
    }

    @Transactional
    public Expense create(Actor actor, UUID campaignId, LocalDate spentOn, BigDecimal amount, String category, String note) {
        requireWriter(actor);
        Campaign campaign = campaigns.findById(campaignId).orElseThrow(ApiException::notFound);
        if (campaign.getStatus() == CampaignStatus.CANCELLED) {
            throw ApiException.conflict("Expenses cannot be added to a cancelled campaign.");
        }
        Expense expense = new Expense();
        expense.setCampaignId(campaignId);
        fill(expense, spentOn, amount, category, note);
        expense.setEnteredBy(actor.id());
        expenses.save(expense);
        audit.record(actor.id(), "EXPENSE_CREATED", "EXPENSE", expense.getId(), Map.of("amount", amount.toPlainString()));
        return expense;
    }

    @Transactional
    public Expense update(Actor actor, UUID id, LocalDate spentOn, BigDecimal amount, String category, String note) {
        requireWriter(actor);
        Expense expense = expenses.findById(id).orElseThrow(ApiException::notFound);
        fill(expense, spentOn == null ? expense.getSpentOn() : spentOn,
                amount == null ? expense.getAmount() : amount,
                category == null ? expense.getCategory() : category,
                note == null ? expense.getNote() : note);
        audit.record(actor.id(), "EXPENSE_UPDATED", "EXPENSE", expense.getId(), Map.of("amount", expense.getAmount().toPlainString()));
        return expense;
    }

    @Transactional
    public void delete(Actor actor, UUID id) {
        requireWriter(actor);
        Expense expense = expenses.findById(id).orElseThrow(ApiException::notFound);
        expenses.delete(expense);
        audit.record(actor.id(), "EXPENSE_DELETED", "EXPENSE", id, Map.of("amount", expense.getAmount().toPlainString()));
    }

    private static void fill(Expense expense, LocalDate spentOn, BigDecimal amount, String category, String note) {
        if (spentOn == null) throw ApiException.validation("Date is required.");
        if (amount == null || amount.signum() <= 0) throw ApiException.validation("Amount must be greater than zero.");
        if (category == null || !CATEGORIES.contains(category)) throw ApiException.validation("Choose a category.");
        expense.setSpentOn(spentOn);
        expense.setAmount(amount);
        expense.setCategory(category);
        expense.setNote(note);
    }

    private static void requireReader(Actor actor) {
        if (actor.role() == Role.CONTRIBUTOR) throw ApiException.forbidden("Expenses are hidden for this role.");
    }

    private static void requireWriter(Actor actor) {
        if (!actor.manages()) throw ApiException.forbidden("You cannot change expenses.");
    }
}
