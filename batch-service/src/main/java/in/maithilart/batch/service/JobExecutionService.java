package in.maithilart.batch.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import in.maithilart.batch.constant.ExecutionStatus;
import in.maithilart.batch.constant.TriggerType;
import in.maithilart.batch.dto.response.JobExecutionResponse;
import in.maithilart.batch.dto.response.JobStepExecutionResponse;
import in.maithilart.batch.entity.JobDefinition;
import in.maithilart.batch.entity.JobExecutionRecord;
import in.maithilart.batch.entity.JobParameter;
import in.maithilart.batch.exception.ResourceNotFoundException;
import in.maithilart.batch.executor.JobExecutor;
import in.maithilart.batch.executor.JobExecutorFactory;
import in.maithilart.batch.repository.JobDefinitionRepository;
import in.maithilart.batch.repository.JobExecutionRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

@Service
public class JobExecutionService {

    private static final Logger log = LoggerFactory.getLogger(JobExecutionService.class);

    private final JobDefinitionRepository jobDefRepo;
    private final JobExecutionRepository jobExecRepo;
    private final JobExecutorFactory executorFactory;
    private final ObjectMapper objectMapper;

    public JobExecutionService(JobDefinitionRepository jobDefRepo,
                               JobExecutionRepository jobExecRepo,
                               JobExecutorFactory executorFactory,
                               ObjectMapper objectMapper) {
        this.jobDefRepo = jobDefRepo;
        this.jobExecRepo = jobExecRepo;
        this.executorFactory = executorFactory;
        this.objectMapper = objectMapper;
    }

    /**
     * Triggers job execution (can run asynchronously for UI non-blocking response).
     */
    @Async
    @Transactional
    public CompletableFuture<JobExecutionRecord> executeJobAsync(Long jobDefId, Map<String, Object> runtimeParams, TriggerType triggerType, String executedBy) {
        JobExecutionRecord record = executeJob(jobDefId, runtimeParams, triggerType, executedBy);
        return CompletableFuture.completedFuture(record);
    }

    @Transactional
    public JobExecutionRecord executeJob(Long jobDefId, Map<String, Object> overrideParams, TriggerType triggerType, String executedBy) {
        JobDefinition job = jobDefRepo.findById(jobDefId)
                .orElseThrow(() -> new ResourceNotFoundException("JobDefinition not found with ID: " + jobDefId));

        if (!"ACTIVE".equalsIgnoreCase(job.getStatus())) {
            throw new IllegalStateException("Cannot run Job [" + job.getJobCode() + "] because it is " + job.getStatus());
        }

        // Merge default parameters with override parameters
        Map<String, Object> finalParams = new HashMap<>();
        if (job.getParameters() != null) {
            for (JobParameter p : job.getParameters()) {
                finalParams.put(p.getParamKey(), p.getParamValue());
            }
        }
        if (overrideParams != null) {
            finalParams.putAll(overrideParams);
        }

        String execId = "EXEC-" + UUID.randomUUID().toString().replace("-", "").substring(0, 16).toUpperCase();
        MDC.put("jobId", job.getJobCode());
        MDC.put("executionId", execId);

        String paramJson = "";
        try {
            paramJson = objectMapper.writeValueAsString(finalParams);
        } catch (JsonProcessingException e) {
            log.warn("Could not serialize parameters to JSON: {}", e.getMessage());
        }

        JobExecutionRecord execRecord = JobExecutionRecord.builder()
                .executionId(execId)
                .jobDefinition(job)
                .triggerType(triggerType != null ? triggerType : TriggerType.MANUAL)
                .status(ExecutionStatus.RUNNING)
                .startTime(LocalDateTime.now())
                .runtimeParameters(paramJson)
                .executedBy(executedBy != null ? executedBy : "SYSTEM")
                .build();

        execRecord = jobExecRepo.save(execRecord);
        log.info("Job [{}] execution initialized with ID [{}] triggered by [{}]", job.getJobCode(), execId, triggerType);

        long startMs = System.currentTimeMillis();

        try {
            JobExecutor executor = executorFactory.getExecutor(job.getJobType());
            executor.execute(job, execRecord, finalParams);

            long duration = System.currentTimeMillis() - startMs;
            execRecord.setStatus(ExecutionStatus.COMPLETED);
            execRecord.setEndTime(LocalDateTime.now());
            execRecord.setDurationMs(duration);
            execRecord.setExitCode(0);
            execRecord.setExitMessage("Job completed successfully in " + duration + " ms");
            log.info("Job [{}] execution [{}] COMPLETED successfully in {} ms", job.getJobCode(), execId, duration);

        } catch (Exception e) {
            long duration = System.currentTimeMillis() - startMs;
            execRecord.setStatus(ExecutionStatus.FAILED);
            execRecord.setEndTime(LocalDateTime.now());
            execRecord.setDurationMs(duration);
            execRecord.setExitCode(1);
            execRecord.setExitMessage("Job failed: " + e.getMessage());
            log.error("Job [{}] execution [{}] FAILED after {} ms: {}", job.getJobCode(), execId, duration, e.getMessage(), e);
        } finally {
            execRecord = jobExecRepo.save(execRecord);
            MDC.remove("jobId");
            MDC.remove("executionId");
        }

        return execRecord;
    }

    @Transactional(readOnly = true)
    public Page<JobExecutionResponse> getExecutionHistory(Long jobDefId, Pageable pageable) {
        Page<JobExecutionRecord> page;
        if (jobDefId != null) {
            page = jobExecRepo.findByJobDefinitionIdOrderByCreatedAtDesc(jobDefId, pageable);
        } else {
            page = jobExecRepo.findAllByOrderByCreatedAtDesc(pageable);
        }
        return page.map(this::mapToResponse);
    }

    @Transactional(readOnly = true)
    public JobExecutionResponse getExecutionDetail(String executionId) {
        JobExecutionRecord record = jobExecRepo.findByExecutionId(executionId)
                .orElseThrow(() -> new ResourceNotFoundException("Execution record not found for: " + executionId));
        return mapToResponse(record);
    }

    public JobExecutionResponse mapToResponse(JobExecutionRecord record) {
        return JobExecutionResponse.builder()
                .id(record.getId())
                .executionId(record.getExecutionId())
                .jobDefinitionId(record.getJobDefinition().getId())
                .jobCode(record.getJobDefinition().getJobCode())
                .jobName(record.getJobDefinition().getJobName())
                .triggerType(record.getTriggerType())
                .status(record.getStatus())
                .startTime(record.getStartTime())
                .endTime(record.getEndTime())
                .durationMs(record.getDurationMs())
                .runtimeParameters(record.getRuntimeParameters())
                .exitCode(record.getExitCode())
                .exitMessage(record.getExitMessage())
                .executedBy(record.getExecutedBy())
                .steps(record.getSteps() != null ? record.getSteps().stream().map(s -> JobStepExecutionResponse.builder()
                        .id(s.getId())
                        .stepName(s.getStepName())
                        .status(s.getStatus())
                        .readCount(s.getReadCount())
                        .writeCount(s.getWriteCount())
                        .filterCount(s.getFilterCount())
                        .skipCount(s.getSkipCount())
                        .startTime(s.getStartTime())
                        .endTime(s.getEndTime())
                        .errorDetails(s.getErrorDetails())
                        .build()).toList() : null)
                .createdAt(record.getCreatedAt())
                .build();
    }
}
