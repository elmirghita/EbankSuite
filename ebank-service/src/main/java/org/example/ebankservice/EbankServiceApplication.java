package org.example.ebankservice;

import org.example.ebankservice.entities.AccountOperation;
import org.example.ebankservice.entities.BankAccount;
import org.example.ebankservice.entities.OperationType;
import org.example.ebankservice.repository.AccountOperationRepository;
import org.example.ebankservice.service.EbankService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.Bean;

@EnableFeignClients
@SpringBootApplication
public class EbankServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(EbankServiceApplication.class, args);
    }

    @Bean
    CommandLineRunner commandLineRunner(EbankService ebankService,
                                        AccountOperationRepository operationRepository) {
        return args -> {
            java.util.Random rnd = new java.util.Random();
            for (int i = 1; i <= 3; i++) {
                for (int j = 0; j < 5; j++) {
                    BankAccount acc = ebankService.save(BankAccount.builder()
                            .type(Math.random() > 0.5 ? "CURRENT ACCOUNT" : "SAVING-ACCOUNT")
                            .balance(1000 + Math.random() * 60000)
                            .customerId(i)
                            .build());

                    if (j < 3) {
                        for (int k = 0; k < 12; k++) {
                            boolean credit = rnd.nextBoolean();
                            operationRepository.save(AccountOperation.builder()
                                    .accountId(acc.getId())
                                    .amount(Math.round((50 + rnd.nextDouble() * 2000) * 100) / 100.0)
                                    .type(credit ? OperationType.CREDIT : OperationType.DEBIT)
                                    .description(credit ? "Virement reçu" : "Paiement carte")
                                    .operationDate(java.time.LocalDateTime.now().minusDays(rnd.nextInt(90)))
                                    .build());
                        }
                    }
                }
            }
        };
    }
}