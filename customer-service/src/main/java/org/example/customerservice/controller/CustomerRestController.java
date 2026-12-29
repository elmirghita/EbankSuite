package org.example.customerservice.controller;

import org.example.customerservice.entities.Customer;
import org.example.customerservice.service.CustomerService;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
public class CustomerRestController {
    private final CustomerService customerService;

    public CustomerRestController(CustomerService customerService) {
        this.customerService = customerService;
    }

    @GetMapping("/customers")
    @PreAuthorize("hasAnyRole('CONSEILLER','SERVICE_INTERNE')")
    public List<Customer> getAllCustomers() {
        return customerService.getAllCustomers();
    }

    /** Le client connecté récupère sa propre fiche (identité = email du jeton). */
    @GetMapping("/customers/me")
    @PreAuthorize("hasRole('CLIENT')")
    public Customer me(@AuthenticationPrincipal Jwt jwt) {
        return customerService.findByEmail(jwt.getClaimAsString("email"));
    }

    @GetMapping("/customers/{id}")
    public Customer findCustomerById(@PathVariable Long id, Authentication auth, @AuthenticationPrincipal Jwt jwt) {
        Customer customer = customerService.findCustomerById(id);
        boolean staff = hasRole(auth, "CONSEILLER") || hasRole(auth, "SERVICE_INTERNE");
        boolean owner = customer.getEmail() != null
                && customer.getEmail().equalsIgnoreCase(jwt.getClaimAsString("email"));
        if (!staff && !owner) {
            throw new AccessDeniedException("Accès refusé : ce client ne vous appartient pas");
        }
        return customer;
    }

    @PostMapping("/customers")
    @PreAuthorize("hasRole('CONSEILLER')")
    public Customer saveCustomer(@RequestBody Customer customer) {
        return customerService.saveCustomer(customer);
    }

    private boolean hasRole(Authentication auth, String role) {
        return auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_" + role));
    }
}