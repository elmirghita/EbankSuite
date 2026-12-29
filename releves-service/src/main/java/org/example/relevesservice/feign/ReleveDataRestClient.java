package org.example.relevesservice.feign;

import org.example.relevesservice.dto.ReleveRow;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@FeignClient(name = "EBANK-SERVICE")
public interface ReleveDataRestClient {

    @GetMapping("/accounts/releve-data")
    List<ReleveRow> getReleveData(@RequestParam("mois") String mois);
}