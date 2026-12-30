package org.example.ebankservice.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.ebankservice.dto.OperationKafkaEvent;
import org.example.ebankservice.entities.AccountOperation;
import org.example.ebankservice.events.AccountOperationRecorded;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@RequiredArgsConstructor
@Slf4j
public class OperationKafkaProducer {
    private final KafkaTemplate<String, OperationKafkaEvent> kafkaTemplate;

    @Value("${app.kafka.topic.operations:operations}")
    private String topic;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void publishOperation(AccountOperationRecorded event) {
        AccountOperation operation = event.operation();
        OperationKafkaEvent payload = new OperationKafkaEvent(
                operation.getId(),
                operation.getAccountId(),
                operation.getType().name(),
                operation.getAmount(),
                operation.getOperationDate().toString()
        );

        try {
            kafkaTemplate.send(topic, operation.getAccountId(), payload)
                    .whenComplete((result, failure) -> {
                        if (failure != null) {
                            log.error("Operation {} was committed but could not be published to Kafka topic {}",
                                    operation.getId(), topic, failure);
                        } else {
                            log.debug("Published operation {} to Kafka topic {}",
                                    operation.getId(), topic);
                        }
                    });
        } catch (RuntimeException failure) {
            log.error("Operation {} was committed but could not be published to Kafka topic {}",
                    operation.getId(), topic, failure);
        }
    }
}
