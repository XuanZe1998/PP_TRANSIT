package com.transit.service;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class AdminDashboardService {

    private final JdbcTemplate jdbcTemplate;

    public Map<String, Object> overview() {
        return overview(null, null);
    }

    public Map<String, Object> overview(String from, String to) {
        LocalDate end = date(to, LocalDate.now());
        LocalDate start = date(from, end.minusDays(29));
        if (start.isAfter(end) || start.isBefore(end.minusDays(365))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Dashboard range must be 1 to 366 days");
        }
        Object[] period = {start.atStartOfDay(), end.plusDays(1).atStartOfDay()};
        String where = " WHERE created_at>=? AND created_at<?";
        String successful = "UPPER(COALESCE(status,'')) IN ('SUCCESS','SUCCESS_ESTIMATED')";
        long requests = queryLong("SELECT COUNT(*) FROM logs" + where, period);
        long success = queryLong("SELECT COUNT(*) FROM logs" + where + " AND " + successful, period);
        long failed = queryLong("SELECT COUNT(*) FROM logs" + where + " AND UPPER(COALESCE(status,''))='FAILED'", period);
        long unknown = Math.max(0, requests - success - failed);
        long tokens = queryLong("SELECT COALESCE(SUM(total_tokens),0) FROM logs" + where, period);
        long revenue = queryLong("SELECT COALESCE(SUM(CASE WHEN COALESCE(sale_amount,0)>0 THEN sale_amount ELSE COALESCE(total_amount,cost,0) END),0) FROM logs" + where + " AND " + successful, period);
        long cost = queryLong("SELECT COALESCE(SUM(cost_amount),0) FROM logs" + where + " AND " + successful, period);
        long grossProfit = revenue - cost;
        long rechargeRevenue = queryLong("SELECT COALESCE(SUM(amount),0) FROM wallet_transactions WHERE type IN ('RECHARGE','REDEEM') AND amount>0 AND created_at>=? AND created_at<?", period);
        long activeUsers = queryLong("SELECT COUNT(*) FROM users WHERE COALESCE(status, 'ACTIVE') = 'ACTIVE'");
        long pendingOrders = queryLong("SELECT COUNT(*) FROM service_orders WHERE status IN ('PENDING', 'CONFIRMED')");

        List<Map<String, Object>> channelHealth = jdbcTemplate.queryForList("""
                SELECT id, name, type, enabled, health_status, cooldown_until, weight, rpm_limit, tpm_limit
                FROM channels
                ORDER BY enabled DESC, health_status ASC, id DESC
                LIMIT 20
                """);
        List<Map<String, Object>> costInversions = jdbcTemplate.queryForList("""
                SELECT id, public_model_name, channel_id, pricing_unit,
                       input_cost_per_million, input_price_per_million,
                       output_cost_per_million, output_price_per_million,
                       cost_unit_price, sale_unit_price
                FROM model_mappings
                WHERE enabled = TRUE AND billing_enabled = TRUE
                  AND (
                    (input_cost_per_million IS NOT NULL AND input_price_per_million IS NOT NULL AND input_price_per_million < input_cost_per_million)
                    OR (output_cost_per_million IS NOT NULL AND output_price_per_million IS NOT NULL AND output_price_per_million < output_cost_per_million)
                    OR (cost_unit_price IS NOT NULL AND sale_unit_price IS NOT NULL AND sale_unit_price < cost_unit_price)
                  )
                ORDER BY id DESC
                LIMIT 20
                """);
        List<Map<String, Object>> riskQueue = new java.util.ArrayList<>(jdbcTemplate.queryForList("""
                SELECT 'CHANNEL' AS type, name AS title, health_status AS severity
                FROM channels
                WHERE enabled = TRUE AND health_status <> 'HEALTHY'
                ORDER BY id DESC
                LIMIT 10
                """));
        for (Map<String, Object> inv : costInversions) {
            riskQueue.add(Map.of(
                    "type", "PRICING",
                    "title", String.valueOf(inv.get("public_model_name")),
                    "severity", "COST_INVERSION"
            ));
        }

        List<Map<String, Object>> topModels = jdbcTemplate.queryForList("""
                SELECT model,
                       COUNT(*) AS requests,
                       COALESCE(SUM(total_tokens), 0) AS tokens,
                       COALESCE(SUM(CASE WHEN COALESCE(sale_amount,0)>0 THEN sale_amount ELSE COALESCE(total_amount,cost,0) END), 0) AS revenue,
                       COALESCE(SUM(cost_amount), 0) AS cost
                FROM logs
                WHERE created_at>=? AND created_at<? AND UPPER(COALESCE(status,'')) IN ('SUCCESS','SUCCESS_ESTIMATED')
                GROUP BY model
                ORDER BY revenue DESC, requests DESC
                LIMIT 10
                """, period);

        List<Map<String, Object>> topChannels = jdbcTemplate.queryForList("""
                SELECT l.channel_id,
                       COALESCE(c.name, CONCAT('Channel #', l.channel_id)) AS channel_name,
                       COUNT(*) AS requests,
                       SUM(CASE WHEN UPPER(COALESCE(l.status,'')) IN ('SUCCESS','SUCCESS_ESTIMATED') THEN 1 ELSE 0 END) AS success_requests,
                       COALESCE(AVG(l.latency_ms), 0) AS avg_latency_ms,
                       COALESCE(SUM(l.cost_amount), 0) AS cost
                FROM logs l
                LEFT JOIN channels c ON c.id = l.channel_id
                WHERE l.created_at>=? AND l.created_at<? AND l.channel_id IS NOT NULL
                GROUP BY l.channel_id, c.name
                ORDER BY requests DESC
                LIMIT 10
                """, period);

        List<Map<String, Object>> topUsers = jdbcTemplate.queryForList("""
                SELECT l.user_id,
                       COALESCE(u.username, CONCAT('User #', l.user_id)) AS username,
                       COUNT(*) AS requests,
                       COALESCE(SUM(l.total_tokens), 0) AS tokens,
                       COALESCE(SUM(CASE WHEN COALESCE(l.sale_amount,0)>0 THEN l.sale_amount ELSE COALESCE(l.total_amount,l.cost,0) END), 0) AS revenue
                FROM logs l
                LEFT JOIN users u ON u.id = l.user_id
                WHERE l.created_at>=? AND l.created_at<? AND l.user_id IS NOT NULL
                  AND UPPER(COALESCE(l.status,'')) IN ('SUCCESS','SUCCESS_ESTIMATED')
                GROUP BY l.user_id, u.username
                ORDER BY revenue DESC, requests DESC
                LIMIT 10
                """, period);

        return Map.ofEntries(
                Map.entry("metrics", Map.ofEntries(
                        Map.entry("requests", requests),
                        Map.entry("successRequests", success),
                        Map.entry("failedRequests", failed),
                        Map.entry("unknownRequests", unknown),
                        Map.entry("successRate", requests == 0 ? 0 : success * 100.0 / requests),
                        Map.entry("consumedTokens", tokens),
                        Map.entry("rechargeRevenue", rechargeRevenue),
                        Map.entry("revenue", revenue),
                        Map.entry("cost", cost),
                        Map.entry("grossProfit", grossProfit),
                        Map.entry("grossMargin", revenue == 0 ? 0 : (revenue - cost) * 100.0 / revenue),
                        Map.entry("costInversionCount", costInversions.size()),
                        Map.entry("activeUsers", activeUsers),
                        Map.entry("pendingOrders", pendingOrders)
                )),
                Map.entry("channelHealth", channelHealth),
                Map.entry("riskQueue", riskQueue),
                Map.entry("costInversions", costInversions),
                Map.entry("topModels", topModels),
                Map.entry("topChannels", topChannels),
                Map.entry("topUsers", topUsers),
                Map.entry("generatedAt", LocalDateTime.now()),
                Map.entry("from", start.toString()),
                Map.entry("to", end.toString())
        );
    }

    private long queryLong(String sql, Object... args) {
        Number number = jdbcTemplate.queryForObject(sql, Number.class, args);
        return number == null ? 0 : number.longValue();
    }

    private LocalDate date(String value, LocalDate fallback) {
        if (value == null || value.isBlank()) return fallback;
        try { return LocalDate.parse(value.trim()); }
        catch (RuntimeException error) { throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Date must use YYYY-MM-DD"); }
    }
}
