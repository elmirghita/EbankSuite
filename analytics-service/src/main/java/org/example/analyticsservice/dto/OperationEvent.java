package org.example.analyticsservice.dto;

public record OperationEvent(
        Long operationId,
        String accountId,
        String type,
        double montant,
        String date
) {
}
