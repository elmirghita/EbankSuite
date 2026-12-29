package org.example.relevesservice.web;

import lombok.RequiredArgsConstructor;
import org.example.relevesservice.entities.Releve;
import org.example.relevesservice.repository.ReleveRepository;
import org.springframework.batch.core.BatchStatus;
import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.job.JobExecution;
import org.springframework.batch.core.job.parameters.JobParameters;
import org.springframework.batch.core.job.parameters.JobParametersBuilder;
import org.springframework.batch.core.launch.JobOperator;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.YearMonth;
import java.util.Date;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/releves")
@RequiredArgsConstructor
public class ReleveBatchController {

    private final JobOperator jobOperator;
    private final Job releveJob;
    private final ReleveRepository releveRepository;


    @PostMapping("/start-job")
    @PreAuthorize("hasRole('CONSEILLER')")
    public Map<String, Object> startJob(@RequestParam(required = false) String mois) throws Exception {
        String m = (mois != null) ? mois : YearMonth.now().minusMonths(1).toString();

        JobParameters params = new JobParametersBuilder()
                .addString("mois", m)
                .addDate("date", new Date())
                .toJobParameters();

        JobExecution execution = jobOperator.start(releveJob, params);

        if (execution.getStatus() != BatchStatus.COMPLETED)
            throw new IllegalStateException("Le job n'est pas terminé : " + execution.getStatus());

        return Map.of(
                "job", execution.getJobInstance().getJobName(),
                "executionId", execution.getId(),
                "status", execution.getStatus().toString(),
                "mois", m);
    }


    @GetMapping
    @PreAuthorize("hasAnyRole('CONSEILLER','SERVICE_INTERNE')")
    public List<Releve> releves(@RequestParam String mois) {
        return releveRepository.findByMois(mois);
    }
}