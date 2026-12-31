package org.example.analyticsservice.web;

import java.io.IOException;
import java.util.List;

import org.example.analyticsservice.dto.AccountAnalytics;
import org.example.analyticsservice.dto.AccountWindowAnalytics;
import org.example.analyticsservice.service.AnalyticsQueryService;
import org.example.analyticsservice.service.AnalyticsSseHub;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
@RequestMapping("/analytics")
@PreAuthorize("hasRole('CONSEILLER')")
public class AnalyticsController {
    private final AnalyticsQueryService queryService;
    private final AnalyticsSseHub sseHub;

    public AnalyticsController(AnalyticsQueryService queryService, AnalyticsSseHub sseHub) {
        this.queryService = queryService;
        this.sseHub = sseHub;
    }

    @GetMapping("/accounts")
    public List<AccountAnalytics> accounts() {
        return queryService.accounts();
    }

    @GetMapping("/accounts/{accountId}")
    public AccountAnalytics account(@PathVariable String accountId) {
        return queryService.account(accountId);
    }

    @GetMapping("/windows")
    public List<AccountWindowAnalytics> windows(@RequestParam(defaultValue = "5") int minutes) {
        return queryService.windows(minutes);
    }

    @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter stream() {
        SseEmitter emitter = sseHub.subscribe();
        try {
            emitter.send(SseEmitter.event()
                    .name("snapshot")
                    .data(queryService.accounts()));
        } catch (IOException | IllegalStateException error) {
            emitter.completeWithError(error);
        }
        return emitter;
    }
}
