package org.example.relevesservice.web;

import lombok.RequiredArgsConstructor;
import org.example.relevesservice.dto.ReleveRow;
import org.example.relevesservice.feign.ReleveDataRestClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class TestController {

    private final ReleveDataRestClient client;

    @GetMapping("/test-data")
    public List<ReleveRow> test(@RequestParam String mois) {
        return client.getReleveData(mois);
    }
}