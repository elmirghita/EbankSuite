package org.example.creditservice.repository;

import org.example.creditservice.entities.DemandeCredit;
import org.example.creditservice.entities.Statut;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;

public interface DemandeCreditRepository extends JpaRepository<DemandeCredit, Long> {
    List<DemandeCredit> findByClientIdOrderByDateDepotDesc(String clientId);

    List<DemandeCredit> findByStatutOrderByDateDepotDesc(Statut statut);

    List<DemandeCredit> findAllByOrderByDateDepotDesc();

    List<DemandeCredit> findByDateDepotGreaterThanEqualAndDateDepotLessThan(Instant debut, Instant fin);
}
