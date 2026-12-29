package org.example.ebankservice.controller;

import org.example.ebankservice.entities.BankAccount;
import org.example.ebankservice.feign.CustomerRestClient;
import org.example.ebankservice.model.Customer;
import org.example.ebankservice.service.EbankService;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class EbankRestController {
    private final EbankService ebankService;
    private final CustomerRestClient customerRestClient;

    public EbankRestController(EbankService ebankService, CustomerRestClient customerRestClient) {
        this.ebankService = ebankService;
        this.customerRestClient = customerRestClient;
    }

    @GetMapping("/accounts")
    @PreAuthorize("hasAnyRole('CONSEILLER','SERVICE_INTERNE')")
    public List<BankAccount> getAllBankAccount() {
        return ebankService.getAllBankAccount();
    }

    @GetMapping("/accounts/me")
    @PreAuthorize("hasRole('CLIENT')")
    public List<BankAccount> myAccounts() {
        Customer me = customerRestClient.getMyCustomer();
        return ebankService.getAccountsByCustomerId(me.getId());
    }

    @GetMapping("/accounts/{id}")
    public BankAccount getBankAccountById(@PathVariable String id, Authentication auth) {
        BankAccount account = ebankService.getBankAccountById(id);
        boolean staff = hasRole(auth, "CONSEILLER") || hasRole(auth, "SERVICE_INTERNE");
        if (!staff) {
            Customer me = customerRestClient.getMyCustomer();
            if (!me.getId().equals(account.getCustomerId())) {
                throw new AccessDeniedException("Accès refusé : ce compte ne vous appartient pas");
            }
        }
        return account;
    }

    @PostMapping("/accounts")
    @PreAuthorize("hasRole('CONSEILLER')")
    public BankAccount save(@RequestBody BankAccount bankAccount) {
        return ebankService.save(bankAccount);
    }

    private boolean hasRole(Authentication auth, String role) {
        return auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_" + role));
    }
}