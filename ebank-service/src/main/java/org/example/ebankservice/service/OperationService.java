package org.example.ebankservice.service;

import lombok.RequiredArgsConstructor;
import org.example.ebankservice.dto.ReleveData;
import org.example.ebankservice.events.AccountOperationRecorded;
import org.example.ebankservice.entities.*;
import org.example.ebankservice.repository.*;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.*;
import java.util.List;

@Service
@RequiredArgsConstructor
public class OperationService {
    private final BankAccountRepository accountRepository;
    private final AccountOperationRepository operationRepository;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional
    public AccountOperation debit(String accountId, double amount, String description) {
        return enregistrer(accountId, amount, OperationType.DEBIT, description, LocalDateTime.now());
    }

    @Transactional
    public AccountOperation credit(String accountId, double amount, String description) {
        return enregistrer(accountId, amount, OperationType.CREDIT, description, LocalDateTime.now());
    }

    @Transactional
    public AccountOperation enregistrer(String accountId, double amount, OperationType type,
                                        String description, LocalDateTime date) {
        if (amount <= 0) throw new IllegalArgumentException("Le montant doit être positif");
        BankAccount account = accountRepository.findById(accountId)
                .orElseThrow(() -> new IllegalArgumentException("Compte introuvable : " + accountId));

        if (type == OperationType.DEBIT) {
            if (account.getBalance() < amount) throw new IllegalArgumentException("Solde insuffisant");
            account.setBalance(account.getBalance() - amount);
        } else {
            account.setBalance(account.getBalance() + amount);
        }

        AccountOperation op = operationRepository.save(AccountOperation.builder()
                .accountId(accountId).amount(amount).type(type)
                .description(description).operationDate(date).build());

        eventPublisher.publishEvent(new AccountOperationRecorded(op));

        return op;
    }

    public List<AccountOperation> historique(String accountId) {
        return operationRepository.findByAccountIdOrderByOperationDateDesc(accountId);
    }

    /** Données du relevé de chaque compte pour un mois donné (utilisé par le batch). */
    public List<ReleveData> releveData(YearMonth mois) {
        LocalDateTime debut = mois.atDay(1).atStartOfDay();
        LocalDateTime fin = mois.plusMonths(1).atDay(1).atStartOfDay();

        return accountRepository.findAll().stream().map(acc -> {
            List<AccountOperation> depuisDebut =
                    operationRepository.findByAccountIdAndOperationDateGreaterThanEqual(acc.getId(), debut);

            // net = crédits - débits depuis le début du mois jusqu'à maintenant
            double net = depuisDebut.stream()
                    .mapToDouble(o -> o.getType() == OperationType.CREDIT ? o.getAmount() : -o.getAmount())
                    .sum();
            double soldeOuverture = acc.getBalance() - net;

            List<AccountOperation> duMois = depuisDebut.stream()
                    .filter(o -> o.getOperationDate().isBefore(fin))
                    .sorted((a, b) -> a.getOperationDate().compareTo(b.getOperationDate()))
                    .toList();

            return new ReleveData(acc.getId(), acc.getCustomerId(), acc.getType(),
                    mois.toString(), soldeOuverture, duMois);
        }).toList();
    }
}