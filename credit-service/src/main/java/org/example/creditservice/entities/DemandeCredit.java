package org.example.creditservice.entities;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Getter
@NoArgsConstructor
public class DemandeCredit {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String reference;

    private String clientId;
    private String clientNom;
    private BigDecimal montant;
    private int dureeMois;

    @Enumerated(EnumType.STRING)
    private Canal canal;

    @Enumerated(EnumType.STRING)
    private Statut statut;

    private String motif;
    private Instant dateDepot;
    private Instant dateDecision;

    @Version
    @JsonIgnore
    private Long version;

    public DemandeCredit(String clientId, String clientNom, BigDecimal montant, int dureeMois, Canal canal) {
        this.reference = "DC-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        this.clientId = clientId;
        this.clientNom = clientNom;
        this.montant = montant;
        this.dureeMois = dureeMois;
        this.canal = canal;
        this.statut = Statut.EN_ATTENTE;
        this.dateDepot = Instant.now();
    }

    public void decider(Statut decision, String motif) {
        this.statut = decision;
        this.motif = motif;
        this.dateDecision = Instant.now();
    }
}
