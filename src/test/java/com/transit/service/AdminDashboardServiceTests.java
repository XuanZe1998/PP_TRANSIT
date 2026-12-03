package com.transit.service;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class AdminDashboardServiceTests {

    @Autowired
    private AdminDashboardService dashboardService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    @SuppressWarnings("unchecked")
    void separatesRechargeConsumptionCostGrossProfitAndDetectsCostInversion() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        String username = "dash-user-" + suffix + "@example.com";
        jdbcTemplate.update(
                "INSERT INTO users(username, password, email, auth_provider, role, status, balance) VALUES (?, '', ?, 'local', 'USER', 'ACTIVE', 50000)",
                username, username);
        Long userId = jdbcTemplate.queryForObject("SELECT id FROM users WHERE username=?", Long.class, username);

        jdbcTemplate.update(
                "INSERT INTO channels(name, type, base_url, api_key, enabled, health_status) VALUES (?, 'openai-compatible', 'https://api.example.com/v1', 'enc', TRUE, 'HEALTHY')",
                "dash-ch-" + suffix);
        Long channelId = jdbcTemplate.queryForObject("SELECT MAX(id) FROM channels WHERE name=?", Long.class, "dash-ch-" + suffix);

        String modelName = "dash-inverted-" + suffix;
        jdbcTemplate.update("""
                INSERT INTO model_mappings(public_model_name, channel_id, channel_model_name, enabled, billing_enabled,
                    pricing_unit, input_cost_per_million, input_price_per_million, output_cost_per_million, output_price_per_million)
                VALUES (?, ?, ?, TRUE, TRUE, 'TOKEN', ?, ?, ?, ?)
                """, modelName, channelId, modelName,
                new BigDecimal("10.00"), new BigDecimal("5.00"),
                new BigDecimal("20.00"), new BigDecimal("25.00"));

        LocalDateTime now = LocalDateTime.now();
        jdbcTemplate.update("""
                INSERT INTO wallet_transactions(user_id, type, amount, balance_after, channel, remark, created_at)
                VALUES (?, 'RECHARGE', 100000, 150000, 'mapay', 'topup', ?)
                """, userId, now);
        jdbcTemplate.update("""
                INSERT INTO logs(user_id, token_key, model, channel_id, prompt_tokens, completion_tokens, total_tokens,
                    cost, sale_amount, cost_amount, total_amount, gross_profit, status, latency_ms, trace_id, created_at)
                VALUES (?, 'sk-***', ?, ?, 100, 50, 150, 5000, 5000, 2000, 5000, 3000, 'SUCCESS', 120, ?, ?)
                """, userId, modelName, channelId, "tr_" + suffix, now);

        String today = LocalDate.now().toString();
        Map<String, Object> overview = dashboardService.overview(today, today);
        Map<String, Object> metrics = (Map<String, Object>) overview.get("metrics");

        assertThat(((Number) metrics.get("rechargeRevenue")).longValue()).isGreaterThanOrEqualTo(100_000L);
        assertThat(((Number) metrics.get("revenue")).longValue()).isGreaterThanOrEqualTo(5_000L);
        assertThat(((Number) metrics.get("cost")).longValue()).isGreaterThanOrEqualTo(2_000L);
        assertThat(((Number) metrics.get("grossProfit")).longValue())
                .isEqualTo(((Number) metrics.get("revenue")).longValue() - ((Number) metrics.get("cost")).longValue());
        assertThat(((Number) metrics.get("costInversionCount")).intValue()).isGreaterThanOrEqualTo(1);

        List<Map<String, Object>> inversions = (List<Map<String, Object>>) overview.get("costInversions");
        assertThat(inversions).anyMatch(row -> modelName.equals(row.get("public_model_name")));

        List<Map<String, Object>> topModels = (List<Map<String, Object>>) overview.get("topModels");
        assertThat(topModels).anySatisfy(row -> {
            assertThat(row.get("model")).isEqualTo(modelName);
            assertThat(((Number) row.get("revenue")).longValue()).isEqualTo(5000L);
            assertThat(((Number) row.get("cost")).longValue()).isEqualTo(2000L);
        });

        List<Map<String, Object>> topChannels = (List<Map<String, Object>>) overview.get("topChannels");
        assertThat(topChannels).anyMatch(row -> ("dash-ch-" + suffix).equals(row.get("channel_name")));

        List<Map<String, Object>> topUsers = (List<Map<String, Object>>) overview.get("topUsers");
        assertThat(topUsers).anyMatch(row -> username.equals(row.get("username")));
    }
}
