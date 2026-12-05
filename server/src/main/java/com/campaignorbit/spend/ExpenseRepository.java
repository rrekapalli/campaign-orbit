package com.campaignorbit.spend;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public interface ExpenseRepository extends JpaRepository<Expense, UUID> {
    List<Expense> findByCampaignIdOrderBySpentOnDesc(UUID campaignId);

    @Query("select coalesce(sum(e.amount), 0) from Expense e where e.campaignId = ?1")
    BigDecimal sumByCampaign(UUID campaignId);
}
