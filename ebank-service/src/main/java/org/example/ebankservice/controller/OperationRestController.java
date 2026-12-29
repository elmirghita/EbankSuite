package org.example.ebankservice.controller;

import lombok.RequiredArgsConstructor;
import org.example.ebankservice.dto.*;
import org.example.ebankservice.entities.*;
import org.example.ebankservice.feign.CustomerRestClient;
import org.example.ebankservice.repository.BankAccountRepository;
import org.example.ebankservice.service.OperationService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.YearMonth;
import java.util.List;
import java.util.Map;

@RestController
@RequiredArgsConstructor
public class OperationRestController {
    private final OperationService operationService;
    private final BankAccountRepository accountRepository;
    private final CustomerRestClient customerRestClient;

    @PostMapping("/accounts/{id}/debit")
    @PreAuthorize("hasRole('CONSEILLER')")
    public AccountOperation debit(@PathVariable String id, @RequestBody OperationRequest req) {
        return operationService.debit(id, req.amount(), req.description());
    }

    @PostMapping("/accounts/{id}/credit")
    @PreAuthorize("hasRole('CONSEILLER')")
    public AccountOperation credit(@PathVariable String id, @RequestBody OperationRequest req) {
        return operationService.credit(id, req.amount(), req.description());
    }

    @GetMapping("/accounts/{id}/operations")
    public List<AccountOperation> operations(@PathVariable String id, Authentication auth) {
        boolean staff = auth.getAuthorities().stream().anyMatch(a ->
                a.getAuthority().equals("ROLE_CONSEILLER") || a.getAuthority().equals("ROLE_SERVICE_INTERNE"));
        if (!staff) {
            BankAccount acc = accountRepository.findById(id)
                    .orElseThrow(() -> new IllegalArgumentException("Compte introuvable : " + id));
            if (acc.getCustomerId() != customerRestClient.getMyCustomer().getId())
                throw new AccessDeniedException("Ce compte ne vous appartient pas");
        }
        return operationService.historique(id);
    }

    @GetMapping("/accounts/releve-data")
    @PreAuthorize("hasAnyRole('SERVICE_INTERNE','CONSEILLER')")
    public List<ReleveData> releveData(@RequestParam String mois) {
        return operationService.releveData(YearMonth.parse(mois));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> badRequest(IllegalArgumentException e) {
        return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
    }
}