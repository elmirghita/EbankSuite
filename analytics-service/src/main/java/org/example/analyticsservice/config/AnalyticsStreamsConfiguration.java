package org.example.analyticsservice.config;

import java.time.Duration;

import org.apache.kafka.common.serialization.Serdes;
import org.apache.kafka.common.utils.Bytes;
import org.apache.kafka.streams.KeyValue;
import org.apache.kafka.streams.StreamsBuilder;
import org.apache.kafka.streams.kstream.Consumed;
import org.apache.kafka.streams.kstream.Grouped;
import org.apache.kafka.streams.kstream.KStream;
import org.apache.kafka.streams.kstream.KTable;
import org.apache.kafka.streams.kstream.Materialized;
import org.apache.kafka.streams.kstream.TimeWindows;
import org.apache.kafka.streams.kstream.Windowed;
import org.apache.kafka.streams.state.KeyValueStore;
import org.apache.kafka.streams.state.WindowStore;
import org.example.analyticsservice.dto.AccountAnalytics;
import org.example.analyticsservice.dto.OperationEvent;
import org.example.analyticsservice.service.AnalyticsSseHub;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.support.serializer.JacksonJsonSerde;

@Configuration(proxyBeanMethods = false)
public class AnalyticsStreamsConfiguration {
    @Bean
    KStream<String, OperationEvent> operationAnalyticsTopology(
            StreamsBuilder streamsBuilder,
            AnalyticsSseHub sseHub
    ) {
        JacksonJsonSerde<OperationEvent> operationSerde = new JacksonJsonSerde<>(OperationEvent.class).ignoreTypeHeaders();
        JacksonJsonSerde<AccountAnalytics> analyticsSerde = new JacksonJsonSerde<>(AccountAnalytics.class);

        KStream<String, OperationEvent> operations = streamsBuilder
                .stream("operations", Consumed.with(Serdes.String(), operationSerde))
                .filter((key, operation) -> operation != null
                        && operation.accountId() != null
                        && operation.type() != null)
                .selectKey((key, operation) -> operation.accountId());

        KTable<String, AccountAnalytics> accountSummaries = operations
                .groupByKey(Grouped.with(Serdes.String(), operationSerde))
                .aggregate(
                        AccountAnalytics::empty,
                        (accountId, operation, current) -> current.add(operation),
                        Materialized.<String, AccountAnalytics, KeyValueStore<Bytes, byte[]>>as(
                                        AnalyticsStores.ACCOUNT_SUMMARY)
                                .withKeySerde(Serdes.String())
                                .withValueSerde(analyticsSerde)
                );

        accountSummaries.toStream().foreach((accountId, summary) -> sseHub.publish(summary));

        operations
                .groupByKey(Grouped.with(Serdes.String(), operationSerde))
                .windowedBy(TimeWindows.ofSizeAndGrace(Duration.ofMinutes(1), Duration.ofSeconds(10)))
                .aggregate(
                        AccountAnalytics::empty,
                        (accountId, operation, current) -> current.add(operation),
                        Materialized.<String, AccountAnalytics, WindowStore<Bytes, byte[]>>as(
                                        AnalyticsStores.ACCOUNT_WINDOWS)
                                .withKeySerde(Serdes.String())
                                .withValueSerde(analyticsSerde)
                );

        return operations;
    }
}
