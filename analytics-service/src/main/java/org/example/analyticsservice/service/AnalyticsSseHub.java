package org.example.analyticsservice.service;

import java.io.IOException;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import org.example.analyticsservice.dto.AccountAnalytics;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@Component
public class AnalyticsSseHub {
    private final Set<SseEmitter> clients = ConcurrentHashMap.newKeySet();

    public SseEmitter subscribe() {
        SseEmitter emitter = new SseEmitter(0L);
        clients.add(emitter);
        Runnable remove = () -> clients.remove(emitter);
        emitter.onCompletion(remove);
        emitter.onTimeout(remove);
        emitter.onError(error -> remove.run());
        return emitter;
    }

    public void publish(AccountAnalytics analytics) {
        for (SseEmitter client : clients) {
            try {
                client.send(SseEmitter.event()
                        .name("account-update")
                        .data(analytics));
            } catch (IOException | IllegalStateException error) {
                clients.remove(client);
                client.completeWithError(error);
            }
        }
    }
}
