package org.example.relevesservice.batch;

import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.example.relevesservice.dto.ReleveRow;
import org.example.relevesservice.entities.LigneReleve;
import org.example.relevesservice.entities.Releve;
import org.example.relevesservice.feign.ReleveDataRestClient;
import org.example.relevesservice.repository.ReleveRepository;
import org.springframework.batch.core.configuration.annotation.StepScope;
import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.Step;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.infrastructure.item.ItemProcessor;
import org.springframework.batch.infrastructure.item.ItemReader;
import org.springframework.batch.infrastructure.item.ItemWriter;
import org.springframework.batch.infrastructure.item.support.ListItemReader;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;

@Configuration
@RequiredArgsConstructor
public class BatchConfig {

    private final ReleveDataRestClient releveDataRestClient;
    private final ReleveRepository releveRepository;
    private final EntityManager entityManager;


    @Bean
    @StepScope
    public ItemReader<ReleveRow> releveItemReader(@Value("#{jobParameters['mois']}") String mois) {
        return new ListItemReader<>(releveDataRestClient.getReleveData(mois));
    }


    @Bean
    public ItemProcessor<ReleveRow, Releve> releveItemProcessor() {
        return row -> {
            if (row.accountId() == null || row.accountId().isBlank())
                throw new IllegalArgumentException("Compte sans identifiant");
            if (row.mois() == null || !row.mois().matches("\\d{4}-\\d{2}"))
                throw new IllegalArgumentException("Mois invalide : " + row.mois());

            Releve releve = new Releve(row);
            for (ReleveRow.OperationRow op : row.operations()) {
                if (op.amount() <= 0)
                    throw new IllegalArgumentException("Montant invalide pour l'opération " + op.id());
                releve.apply(new LigneReleve(op, releve));
            }
            return releve;
        };
    }


    @Bean
    public ItemWriter<Releve> releveItemWriter() {
        return chunk -> {
            for (Releve releve : chunk) {
                releveRepository.findByAccountIdAndMois(releve.getAccountId(), releve.getMois())
                        .ifPresent(ancien -> {
                            entityManager.remove(ancien);
                            entityManager.flush();
                        });
                entityManager.persist(releve);
            }
            entityManager.flush();
        };
    }


    @Bean
    public Step releveStep(JobRepository jobRepository,
                           PlatformTransactionManager transactionManager,
                           ItemReader<ReleveRow> releveItemReader) {
        return new StepBuilder("releveStep", jobRepository)
                .<ReleveRow, Releve>chunk(5)
                .transactionManager(transactionManager)
                .reader(releveItemReader)
                .processor(releveItemProcessor())
                .writer(releveItemWriter())
                .build();
    }

    // 5) JOB : enchaîne les steps
    @Bean
    public Job releveJob(JobRepository jobRepository, Step releveStep) {
        return new JobBuilder("releveJob", jobRepository)
                .start(releveStep)
                .build();
    }
}