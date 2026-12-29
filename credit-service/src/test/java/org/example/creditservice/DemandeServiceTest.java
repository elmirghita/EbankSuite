package org.example.creditservice;

import org.example.creditservice.entities.Canal;
import org.example.creditservice.entities.DemandeCredit;
import org.example.creditservice.entities.Statut;
import org.example.creditservice.repository.DemandeCreditRepository;
import org.example.creditservice.service.DemandeDejaTraiteeException;
import org.example.creditservice.service.DemandeService;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

class DemandeServiceTest {

    private final DemandeCreditRepository repository = mock(DemandeCreditRepository.class);
    private final DemandeService service = new DemandeService(repository);

    private DemandeCredit demandeDeClient1() {
        DemandeCredit d = new DemandeCredit("client1", "Client Un", BigDecimal.valueOf(5000), 12, Canal.ANGULAR);
        when(repository.findById(1L)).thenReturn(Optional.of(d));
        return d;
    }

    @Test
    void client2NePeutPasConsulterLaDemandeDeClient1() {
        demandeDeClient1();
        assertThrows(AccessDeniedException.class, () -> service.consulter(1L, "client2", false));
    }

    @Test
    void uneDecisionNePeutPasEtreModifiee() {
        demandeDeClient1();
        service.decider(1L, Statut.ACCEPTEE, "Dossier complet");
        assertThrows(DemandeDejaTraiteeException.class, () -> service.decider(1L, Statut.REFUSEE, "Non"));
    }
}
