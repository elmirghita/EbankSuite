package org.example.ebankservice.repository;

import org.example.ebankservice.entities.AccountOperation;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDateTime;
import java.util.List;

public interface AccountOperationRepository extends JpaRepository<AccountOperation, Long> {
    List<AccountOperation> findByAccountIdOrderByOperationDateDesc(String accountId);
    List<AccountOperation> findByAccountIdAndOperationDateGreaterThanEqual(String accountId, LocalDateTime from);
}