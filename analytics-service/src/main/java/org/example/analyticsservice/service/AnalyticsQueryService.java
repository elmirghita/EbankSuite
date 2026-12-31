package org.example.analyticsservice.service;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import org.apache.kafka.streams.KafkaStreams;
import org.apache.kafka.streams.errors.InvalidStateStoreException;
import org.apache.kafka.streams.kstream.Windowed;
import org.apache.kafka.streams.state.KeyValueIterator;
import org.apache.kafka.streams.state.QueryableStoreTypes;
import org.apache.kafka.streams.state.ReadOnlyKeyValueStore;
import org.apache.kafka.streams.state.ReadOnlyWindowStore;
import org.apache.kafka.streams.state.StoreQueryParameters;
import org.example.analyticsservice.config.AnalyticsStores;
import org.example.analyticsservice.dto.AccountAnalytics;
import org.example.analyticsservice.dto.AccountWindowAnalytics;
import org.springframework.http.HttpStatus;
import org.springframework.kafka.config.StreamsBuilderFactoryBean;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AnalyticsQueryService {
    private final StreamsBuilderFactoryBean streamsFactory;

    public AnalyticsQueryService(StreamsBuilderFactoryBean streamsFactory) {
        this.streamsFactory = streamsFactory;
    }

    public List<AccountAnalytics> accounts() {
        ReadOnlyKeyValueStore<String, AccountAnalytics> store = accountStore();
        List<AccountAnalytics> result = new ArrayList<>();
        try (KeyValueIterator<String, AccountAnalytics> entries = store.all()) {
            while (entries.hasNext()) {
                result.add(entries.next().value);
            }
        }
        result.sort(Comparator.comparing(AccountAnalytics::accountId));
        return result;
    }

    public AccountAnalytics account(String accountId) {
        AccountAnalytics analytics = accountStore().get(accountId);
        if (analytics == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Aucune opération pour ce compte");
        }
        return analytics;
    }

    public List<AccountWindowAnalytics> windows(int minutes) {
        if (minutes < 1 || minutes > 60) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La fenêtre doit être comprise entre 1 et 60 minutes");
        }

        Instant end = Instant.now();
        Instant start = end.minus(Duration.ofMinutes(minutes));
        ReadOnlyWindowStore<String, AccountAnalytics> store = windowStore();
        List<AccountWindowAnalytics> result = new ArrayList<>();
        try (KeyValueIterator<Windowed<String>, AccountAnalytics> entries = store.fetchAll(start, end)) {
            while (entries.hasNext()) {
                var entry = entries.next();
                result.add(AccountWindowAnalytics.from(
                        entry.value,
                        Instant.ofEpochMilli(entry.key.window().start()),
                        Instant.ofEpochMilli(entry.key.window().end())
                ));
            }
        }
        result.sort(Comparator.comparing(AccountWindowAnalytics::windowStart)
                .thenComparing(AccountWindowAnalytics::accountId));
        return result;
    }

    private ReadOnlyKeyValueStore<String, AccountAnalytics> accountStore() {
        try {
            return streams().store(StoreQueryParameters.fromNameAndType(
                    AnalyticsStores.ACCOUNT_SUMMARY,
                    QueryableStoreTypes.keyValueStore()
            ));
        } catch (InvalidStateStoreException | IllegalStateException error) {
            throw unavailable();
        }
    }

    private ReadOnlyWindowStore<String, AccountAnalytics> windowStore() {
        try {
            return streams().store(StoreQueryParameters.fromNameAndType(
                    AnalyticsStores.ACCOUNT_WINDOWS,
                    QueryableStoreTypes.windowStore()
            ));
        } catch (InvalidStateStoreException | IllegalStateException error) {
            throw unavailable();
        }
    }

    private KafkaStreams streams() {
        KafkaStreams streams = streamsFactory.getKafkaStreams();
        if (streams == null) {
            throw unavailable();
        }
        return streams;
    }

    private ResponseStatusException unavailable() {
        return new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Les stores Kafka Streams ne sont pas prêts");
    }
}
