package org.example.ebankservice.dto;

import org.example.ebankservice.entities.AccountOperation;
import java.util.List;

public record ReleveData(
        String accountId,
        Long customerId,
        String accountType,
        String mois,
        double soldeOuverture,
        List<AccountOperation> operations) {}