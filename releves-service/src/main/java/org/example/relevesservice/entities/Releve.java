package org.example.relevesservice.entities;

import jakarta.persistence.*;
import lombok.*;
import org.example.relevesservice.dto.ReleveRow;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(uniqueConstraints = @UniqueConstraint(columnNames = {"accountId", "mois"}))
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Releve {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String accountId;
    private Long customerId;
    private String accountType;
    private String mois;                 // ex : 2026-12
    private BigDecimal soldeOuverture;
    private BigDecimal totalCredits;
    private BigDecimal totalDebits;
    private BigDecimal soldeCloture;
    private int nombreOperations;
    private Instant dateGeneration;

    @OneToMany(mappedBy = "releve", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("operationDate ASC")
    @Builder.Default
    private List<LigneReleve> lignes = new ArrayList<>();


    public Releve(ReleveRow row) {
        this.accountId = row.accountId();
        this.customerId = row.customerId();
        this.accountType = row.accountType();
        this.mois = row.mois();
        this.soldeOuverture = BigDecimal.valueOf(row.soldeOuverture()).setScale(2, RoundingMode.HALF_UP);
        this.totalCredits = BigDecimal.ZERO;
        this.totalDebits = BigDecimal.ZERO;
        this.soldeCloture = this.soldeOuverture;
        this.nombreOperations = 0;
        this.dateGeneration = Instant.now();
        this.lignes = new ArrayList<>();
    }


    public void apply(LigneReleve ligne) {
        if ("CREDIT".equals(ligne.getType())) {
            totalCredits = totalCredits.add(ligne.getAmount());
            soldeCloture = soldeCloture.add(ligne.getAmount());
        } else {
            totalDebits = totalDebits.add(ligne.getAmount());
            soldeCloture = soldeCloture.subtract(ligne.getAmount());
        }
        nombreOperations++;
        lignes.add(ligne);
    }
}