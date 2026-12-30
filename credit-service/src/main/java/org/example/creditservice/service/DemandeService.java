package org.example.creditservice.service;

import lombok.RequiredArgsConstructor;
import org.example.creditservice.dto.Stats;
import org.example.creditservice.entities.Canal;
import org.example.creditservice.entities.DemandeCredit;
import org.example.creditservice.entities.Statut;
import org.example.creditservice.repository.DemandeCreditRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

@Service
@Transactional
@RequiredArgsConstructor
public class DemandeService {

    private static final BigDecimal MONTANT_MIN = BigDecimal.valueOf(1_000);
    private static final BigDecimal MONTANT_MAX = BigDecimal.valueOf(1_000_000);

    private final DemandeCreditRepository repository;

    /** Utilisé par Angular (REST) et par Telegram (MCP, partie P3). */
    public DemandeCredit deposer(String clientId, String clientNom, BigDecimal montant, int dureeMois, Canal canal) {
        if (montant == null || montant.compareTo(MONTANT_MIN) < 0 || montant.compareTo(MONTANT_MAX) > 0)
            throw new IllegalArgumentException("Le montant doit être entre 1 000 et 1 000 000");
        if (dureeMois < 6 || dureeMois > 360)
            throw new IllegalArgumentException("La durée doit être entre 6 et 360 mois");
        return repository.save(new DemandeCredit(clientId, clientNom, montant, dureeMois, canal));
    }

    public DemandeCredit decider(Long id, Statut decision, String motif) {
        if (decision == null || decision == Statut.EN_ATTENTE)
            throw new IllegalArgumentException("La décision doit être ACCEPTEE ou REFUSEE");
        if (motif == null || motif.isBlank())
            throw new IllegalArgumentException("Le motif est obligatoire");
        DemandeCredit demande = trouver(id);
        if (demande.getStatut() != Statut.EN_ATTENTE)
            throw new DemandeDejaTraiteeException(demande.getReference());
        demande.decider(decision, motif.trim());
        return demande;
    }

    @Transactional(readOnly = true)
    public DemandeCredit consulter(Long id, String userId, boolean conseiller) {
        DemandeCredit demande = trouver(id);
        if (!conseiller && !demande.getClientId().equals(userId))
            throw new AccessDeniedException("Cette demande ne vous appartient pas");
        return demande;
    }

    @Transactional(readOnly = true)
    public List<DemandeCredit> duClient(String clientId) {
        return repository.findByClientIdOrderByDateDepotDesc(clientId);
    }

    @Transactional(readOnly = true)
    public List<DemandeCredit> toutes(Statut statut) {
        return statut == null
                ? repository.findAllByOrderByDateDepotDesc()
                : repository.findByStatutOrderByDateDepotDesc(statut);
    }

    /** Période de dépôt : du et au sont inclus et facultatifs. */
    @Transactional(readOnly = true)
    public Stats stats(LocalDate du, LocalDate au) {
        ZoneId zone = ZoneId.systemDefault();
        Instant debut = du == null ? Instant.EPOCH : du.atStartOfDay(zone).toInstant();
        Instant fin = au == null ? Instant.now().plus(Duration.ofDays(1)) : au.plusDays(1).atStartOfDay(zone).toInstant();
        List<DemandeCredit> demandes = repository.findByDateDepotGreaterThanEqualAndDateDepotLessThan(debut, fin);

        double delaiMoyen = demandes.stream()
                .filter(d -> d.getDateDecision() != null)
                .mapToDouble(d -> Duration.between(d.getDateDepot(), d.getDateDecision()).toSeconds() / 3600.0)
                .average()
                .orElse(0);

        return new Stats(
                compter(demandes, Statut.EN_ATTENTE),
                compter(demandes, Statut.ACCEPTEE),
                compter(demandes, Statut.REFUSEE),
                delaiMoyen);
    }

    private long compter(List<DemandeCredit> demandes, Statut statut) {
        return demandes.stream().filter(d -> d.getStatut() == statut).count();
    }

    private DemandeCredit trouver(Long id) {
        return repository.findById(id).orElseThrow(() -> new DemandeIntrouvableException(id));
    }
}
