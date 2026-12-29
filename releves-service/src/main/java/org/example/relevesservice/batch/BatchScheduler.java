package org.example.relevesservice.batch;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.job.JobExecution;
import org.springframework.batch.core.job.parameters.JobParameters;
import org.springframework.batch.core.job.parameters.JobParametersBuilder;
import org.springframework.batch.core.launch.JobOperator;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.YearMonth;
import java.time.ZoneId;
import java.util.Date;

@Component
@RequiredArgsConstructor
@Slf4j
public class BatchScheduler {

    private final JobOperator jobOperator;
    private final Job releveJob;

    @Scheduled(cron = "${releves.cron}", zone = "Africa/Casablanca")
    public void genererRelevesDuMoisPrecedent() {
        String mois = YearMonth.now(ZoneId.of("Africa/Casablanca")).minusMonths(1).toString();
        try {
            JobParameters params = new JobParametersBuilder()
                    .addString("mois", mois)
                    .addDate("date", new Date())
                    .toJobParameters();

            JobExecution execution = jobOperator.start(releveJob, params);
            log.info("⏰ Batch planifié : job={} executionId={} mois={} status={}",
                    execution.getJobInstance().getJobName(), execution.getId(), mois, execution.getStatus());
        } catch (Exception e) {
            log.error("⏰ Échec du batch planifié pour le mois {} : {}", mois, e.getMessage());
        }
    }
}