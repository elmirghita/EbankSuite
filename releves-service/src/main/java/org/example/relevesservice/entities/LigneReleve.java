package org.example.relevesservice.entities;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.*;
import lombok.*;
import org.example.relevesservice.dto.ReleveRow;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;

@Entity
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class LigneReleve {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long operationId;
    private LocalDateTime operationDate;
    private BigDecimal amount;
    private String type;          // DEBIT ou CREDIT
    private String description;

    @ManyToOne
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private Releve releve;

    /** Comme le prof : un constructeur qui transfère les données brutes (DTO) vers l'entité. */
    public LigneReleve(ReleveRow.OperationRow row, Releve releve) {
        this.operationId = row.id();
        this.operationDate = row.operationDate();
        this.amount = BigDecimal.valueOf(row.amount()).setScale(2, RoundingMode.HALF_UP);
        this.type = row.type();
        this.description = row.description();
        this.releve = releve;
    }
}