package org.example.analyticsservice.dto;

import java.math.BigDecimal;
import java.time.Instant;

public record AccountWindowAnalytics(
        String accountId,
        Instant windowStart,
        Instant windowEnd,
        long operationCount,
        BigDecimal totalCredits,
        BigDecimal totalDebits
) {
    public static AccountWindowAnalytics from(AccountAnalytics analytics, Instant start, Instant end) {
        return new AccountWindowAnalytics(
                analytics.accountId(),
                start,
                end,
                analytics.operationCount(),
                analytics.totalCredits(),
                analytics.totalDebits()
        );
    }
}
