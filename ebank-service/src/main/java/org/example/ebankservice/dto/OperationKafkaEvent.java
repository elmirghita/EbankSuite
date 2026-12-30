package org.example.ebankservice.dto;

public record OperationKafkaEvent(
        Long operationId,
        String accountId,
        String type,
        double montant,
        String date
) {
}
