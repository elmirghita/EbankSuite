package org.example.creditservice.web;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.example.creditservice.dto.DecisionRequest;
import org.example.creditservice.dto.DepotRequest;
import org.example.creditservice.dto.Stats;
import org.example.creditservice.entities.Canal;
import org.example.creditservice.entities.DemandeCredit;
import org.example.creditservice.entities.Statut;
import org.example.creditservice.service.DemandeService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/credits")
@RequiredArgsConstructor
public class DemandeController {

    private final DemandeService service;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('CLIENT')")
    public DemandeCredit deposer(@Valid @RequestBody DepotRequest request, @AuthenticationPrincipal Jwt jwt) {
        return service.deposer(jwt.getSubject(), jwt.getClaimAsString("name"),
                request.montant(), request.dureeMois(), Canal.ANGULAR);
    }

    @GetMapping("/mes-demandes")
    @PreAuthorize("hasRole('CLIENT')")
    public List<DemandeCredit> mesDemandes(@AuthenticationPrincipal Jwt jwt) {
        return service.duClient(jwt.getSubject());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('CLIENT', 'CONSEILLER')")
    public DemandeCredit consulter(@PathVariable Long id, JwtAuthenticationToken auth) {
        boolean conseiller = auth.getAuthorities().stream()
                .anyMatch(a -> "ROLE_CONSEILLER".equals(a.getAuthority()));
        return service.consulter(id, auth.getToken().getSubject(), conseiller);
    }

    @GetMapping
    @PreAuthorize("hasRole('CONSEILLER')")
    public List<DemandeCredit> toutes(@RequestParam(required = false) Statut statut) {
        return service.toutes(statut);
    }

    @PatchMapping("/{id}/decision")
    @PreAuthorize("hasRole('CONSEILLER')")
    public DemandeCredit decider(@PathVariable Long id, @Valid @RequestBody DecisionRequest request) {
        return service.decider(id, request.decision(), request.motif());
    }

    @GetMapping("/stats")
    @PreAuthorize("hasRole('CONSEILLER')")
    public Stats stats(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate du,
                       @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate au) {
        return service.stats(du, au);
    }
}
