package org.example.analyticsservice.dto;

import java.math.BigDecimal;
import java.math.RoundingMode;

public record AccountAnalytics(
        String accountId,
        long operationCount,
        BigDecimal totalCredits,
        BigDecimal totalDebits,
        String lastOperationAt
) {
    public static AccountAnalytics empty() {
        return new AccountAnalytics(null, 0, BigDecimal.ZERO, BigDecimal.ZERO, null);
    }

    public AccountAnalytics add(OperationEvent operation) {
        BigDecimal amount = BigDecimal.valueOf(operation.montant()).setScale(2, RoundingMode.HALF_UP);
        BigDecimal credits = totalCredits;
        BigDecimal debits = totalDebits;

        if ("CREDIT".equalsIgnoreCase(operation.type())) {
            credits = credits.add(amount);
        } else if ("DEBIT".equalsIgnoreCase(operation.type())) {
            debits = debits.add(amount);
        }

        return new AccountAnalytics(
                operation.accountId(),
                operationCount + 1,
                credits,
                debits,
                operation.date()
        );
    }

    public BigDecimal netAmount() {
        return totalCredits.subtract(totalDebits);
    }
}
