package org.example.relevesservice.dto;

import java.time.LocalDateTime;
import java.util.List;

public record ReleveRow(
        String accountId,
        Long customerId,
        String accountType,
        String mois,
        double soldeOuverture,
        List<OperationRow> operations) {

    public record OperationRow(
            Long id,
            String accountId,
            LocalDateTime operationDate,
            double amount,
            String type,
            String description) {}
}