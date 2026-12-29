package org.example.relevesservice.repository;

import org.example.relevesservice.entities.Releve;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ReleveRepository extends JpaRepository<Releve, Long> {
    Optional<Releve> findByAccountIdAndMois(String accountId, String mois);
    List<Releve> findByCustomerIdOrderByMoisDesc(Long customerId);
    List<Releve> findByMois(String mois);
}