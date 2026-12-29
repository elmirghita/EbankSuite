package org.example.relevesservice.web;

import lombok.RequiredArgsConstructor;
import org.example.relevesservice.dto.Customer;
import org.example.relevesservice.entities.Releve;
import org.example.relevesservice.feign.CustomerRestClient;
import org.example.relevesservice.repository.ReleveRepository;
import org.example.relevesservice.service.RelevePdfService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.Objects;

@RestController
@RequestMapping("/releves")
@RequiredArgsConstructor
public class ReleveClientController {

    private final ReleveRepository releveRepository;
    private final CustomerRestClient customerRestClient;
    private final RelevePdfService relevePdfService;

    /** Les relevés du client connecté, du plus récent au plus ancien. */
    @GetMapping("/me")
    @PreAuthorize("hasRole('CLIENT')")
    public List<Releve> mesReleves() {
        Customer me = customerRestClient.getMyCustomer();
        return releveRepository.findByCustomerIdOrderByMoisDesc(me.id());
    }

    /** Téléchargement du PDF : propriétaire du relevé ou conseiller. */
    @GetMapping("/{id}/pdf")
    @Transactional(readOnly = true)
    public ResponseEntity<byte[]> pdf(@PathVariable Long id, Authentication auth) {
        Releve releve = releveRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Relevé introuvable : " + id));

        boolean staff = auth.getAuthorities().stream().anyMatch(a ->
                a.getAuthority().equals("ROLE_CONSEILLER") || a.getAuthority().equals("ROLE_SERVICE_INTERNE"));

        String nomClient;
        if (staff) {
            nomClient = customerRestClient.getCustomerById(releve.getCustomerId()).name();
        } else {
            Customer me = customerRestClient.getMyCustomer();
            if (!Objects.equals(me.id(), releve.getCustomerId()))
                throw new AccessDeniedException("Ce relevé ne vous appartient pas");
            nomClient = me.name();
        }

        byte[] pdf = relevePdfService.generer(releve, nomClient);
        String fichier = "releve-" + releve.getMois() + "-" + releve.getAccountId().substring(0, 8) + ".pdf";

        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + fichier + "\"")
                .body(pdf);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> notFound(IllegalArgumentException e) {
        return ResponseEntity.status(404).body(Map.of("error", e.getMessage()));
    }
}