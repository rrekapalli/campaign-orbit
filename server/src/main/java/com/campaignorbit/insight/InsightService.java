package com.campaignorbit.insight;

import com.campaignorbit.identity.Actor;
import com.campaignorbit.identity.Role;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.sql.Date;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class InsightService {
    private final JdbcTemplate jdbc;

    public InsightService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public Map<String, Object> dashboard(Actor actor, LocalDate from, LocalDate to, UUID campaignId) {
        LocalDate start = from == null ? LocalDate.now().withDayOfMonth(1) : from;
        LocalDate end = to == null ? start.plusMonths(1) : to;
        if (actor.role() == Role.CONTRIBUTOR) {
            return Map.of(
                    "from", start,
                    "to", end,
                    "scope", "mine",
                    "note", "Source is the link captured on the lead.",
                    "mine", mine(actor.id(), start, end));
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("from", start);
        body.put("to", end);
        body.put("scope", "company");
        body.put("note", "Source is the link captured on the lead.");
        body.put("campaignsByStatus", jdbc.queryForList("select status, count(*) as count from campaign group by status"));
        body.put("budget", money("select coalesce(sum(budget_amount),0) from campaign where starts_on < ? and ends_on >= ?", Date.valueOf(end), Date.valueOf(start)));
        body.put("spend", money("select coalesce(sum(amount),0) from expense where spent_on >= ? and spent_on < ?", Date.valueOf(start), Date.valueOf(end)));
        body.put("leads", count("select count(*) from lead where created_at >= ? and created_at < ?", ts(start), ts(end)));
        body.put("won", count("select count(*) from lead where status = 'WON' and won_on >= ? and won_on < ?", Date.valueOf(start), Date.valueOf(end)));
        body.put("wonAmount", money("select coalesce(sum(won_amount),0) from lead where status = 'WON' and won_on >= ? and won_on < ?", Date.valueOf(start), Date.valueOf(end)));
        body.put("byCampaign", byCampaign(start, end, campaignId));
        body.put("byPerson", byPerson(start, end));
        return body;
    }

    private Map<String, Object> mine(UUID userId, LocalDate start, LocalDate end) {
        return Map.of(
                "assignments", jdbc.queryForList("""
                        select c.id, c.code, c.title, c.status
                        from assignment a join campaign c on c.id = a.campaign_id
                        where a.user_id = ? and a.status = 'ACTIVE' and c.status = 'ACTIVE'
                        """, userId),
                "visits", count("""
                        select count(*) from visit v
                        join tracking_link l on l.id = v.tracking_link_id
                        join assignment a on a.id = l.assignment_id
                        where a.user_id = ? and v.visited_at >= ? and v.visited_at < ?
                        """, userId, ts(start), ts(end)),
                "leads", count("select count(*) from lead where owner_user_id = ? and created_at >= ? and created_at < ?", userId, ts(start), ts(end)),
                "wonAmount", money("select coalesce(sum(won_amount),0) from lead where owner_user_id = ? and status = 'WON' and won_on >= ? and won_on < ?", userId, Date.valueOf(start), Date.valueOf(end)));
    }

    private List<Map<String, Object>> byCampaign(LocalDate start, LocalDate end, UUID campaignId) {
        String sql = """
                select c.id, c.code, c.title,
                  (select count(*) from lead l where l.campaign_id = c.id and l.created_at >= ? and l.created_at < ?) as leads,
                  (select count(*) from lead l where l.campaign_id = c.id and l.status = 'WON' and l.won_on >= ? and l.won_on < ?) as won,
                  (select coalesce(sum(l.won_amount),0) from lead l where l.campaign_id = c.id and l.status = 'WON' and l.won_on >= ? and l.won_on < ?) as won_amount,
                  (select coalesce(sum(e.amount),0) from expense e where e.campaign_id = c.id and e.spent_on >= ? and e.spent_on < ?) as spend
                from campaign c
                where c.starts_on < ? and c.ends_on >= ?
                """ + (campaignId == null ? "" : " and c.id = ? ") + " order by c.title";
        Object[] args = campaignId == null
                ? new Object[]{ts(start), ts(end), Date.valueOf(start), Date.valueOf(end), Date.valueOf(start), Date.valueOf(end), Date.valueOf(start), Date.valueOf(end), Date.valueOf(end), Date.valueOf(start)}
                : new Object[]{ts(start), ts(end), Date.valueOf(start), Date.valueOf(end), Date.valueOf(start), Date.valueOf(end), Date.valueOf(start), Date.valueOf(end), Date.valueOf(end), Date.valueOf(start), campaignId};
        return jdbc.queryForList(sql, args);
    }

    private List<Map<String, Object>> byPerson(LocalDate start, LocalDate end) {
        return jdbc.queryForList("""
                select u.id, u.name,
                  count(l.id) as leads,
                  coalesce(sum(case when l.status = 'WON' and l.won_on >= ? and l.won_on < ? then l.won_amount else 0 end), 0) as won_amount
                from app_user u
                left join lead l on l.owner_user_id = u.id and l.created_at >= ? and l.created_at < ?
                group by u.id, u.name
                order by won_amount desc, u.name
                """, Date.valueOf(start), Date.valueOf(end), ts(start), ts(end));
    }

    private long count(String sql, Object... args) {
        Long value = jdbc.queryForObject(sql, Long.class, args);
        return value == null ? 0 : value;
    }

    private BigDecimal money(String sql, Object... args) {
        BigDecimal value = jdbc.queryForObject(sql, BigDecimal.class, args);
        return value == null ? BigDecimal.ZERO : value;
    }

    private static Timestamp ts(LocalDate day) {
        return Timestamp.valueOf(LocalDateTime.of(day, java.time.LocalTime.MIDNIGHT));
    }
}
