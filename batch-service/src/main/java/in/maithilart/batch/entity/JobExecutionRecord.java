package in.maithilart.batch.entity;

import in.maithilart.batch.constant.ExecutionStatus;
import in.maithilart.batch.constant.TriggerType;
import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "batch_job_execution", schema = "batch_schema")
public class JobExecutionRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "execution_id", nullable = false, unique = true, length = 64)
    private String executionId;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "job_definition_id", nullable = false)
    private JobDefinition jobDefinition;

    @Enumerated(EnumType.STRING)
    @Column(name = "trigger_type", nullable = false, length = 20)
    private TriggerType triggerType;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private ExecutionStatus status;

    @Column(name = "start_time")
    private LocalDateTime startTime;

    @Column(name = "end_time")
    private LocalDateTime endTime;

    @Column(name = "duration_ms")
    private Long durationMs;

    @Column(name = "runtime_parameters", columnDefinition = "TEXT")
    private String runtimeParameters; // JSON format

    @Column(name = "exit_code")
    private Integer exitCode;

    @Column(name = "exit_message", columnDefinition = "TEXT")
    private String exitMessage;

    @Column(name = "executed_by", length = 100)
    private String executedBy = "SYSTEM";

    @OneToMany(mappedBy = "jobExecution", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    private List<JobStepExecutionRecord> steps = new ArrayList<>();

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    public JobExecutionRecord() {
    }

    public JobExecutionRecord(Long id, String executionId, JobDefinition jobDefinition,
                              TriggerType triggerType, ExecutionStatus status,
                              LocalDateTime startTime, LocalDateTime endTime, Long durationMs,
                              String runtimeParameters, Integer exitCode, String exitMessage,
                              String executedBy, List<JobStepExecutionRecord> steps,
                              LocalDateTime createdAt) {
        this.id = id;
        this.executionId = executionId;
        this.jobDefinition = jobDefinition;
        this.triggerType = triggerType;
        this.status = status;
        this.startTime = startTime;
        this.endTime = endTime;
        this.durationMs = durationMs;
        this.runtimeParameters = runtimeParameters;
        this.exitCode = exitCode;
        this.exitMessage = exitMessage;
        this.executedBy = executedBy != null ? executedBy : "SYSTEM";
        this.steps = steps != null ? steps : new ArrayList<>();
        this.createdAt = createdAt;
    }

    public void addStep(JobStepExecutionRecord step) {
        if (steps == null) {
            steps = new ArrayList<>();
        }
        steps.add(step);
        step.setJobExecution(this);
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private Long id;
        private String executionId;
        private JobDefinition jobDefinition;
        private TriggerType triggerType;
        private ExecutionStatus status;
        private LocalDateTime startTime;
        private LocalDateTime endTime;
        private Long durationMs;
        private String runtimeParameters;
        private Integer exitCode;
        private String exitMessage;
        private String executedBy = "SYSTEM";
        private List<JobStepExecutionRecord> steps = new ArrayList<>();
        private LocalDateTime createdAt;

        public Builder id(Long id) {
            this.id = id;
            return this;
        }

        public Builder executionId(String executionId) {
            this.executionId = executionId;
            return this;
        }

        public Builder jobDefinition(JobDefinition jobDefinition) {
            this.jobDefinition = jobDefinition;
            return this;
        }

        public Builder triggerType(TriggerType triggerType) {
            this.triggerType = triggerType;
            return this;
        }

        public Builder status(ExecutionStatus status) {
            this.status = status;
            return this;
        }

        public Builder startTime(LocalDateTime startTime) {
            this.startTime = startTime;
            return this;
        }

        public Builder endTime(LocalDateTime endTime) {
            this.endTime = endTime;
            return this;
        }

        public Builder durationMs(Long durationMs) {
            this.durationMs = durationMs;
            return this;
        }

        public Builder runtimeParameters(String runtimeParameters) {
            this.runtimeParameters = runtimeParameters;
            return this;
        }

        public Builder exitCode(Integer exitCode) {
            this.exitCode = exitCode;
            return this;
        }

        public Builder exitMessage(String exitMessage) {
            this.exitMessage = exitMessage;
            return this;
        }

        public Builder executedBy(String executedBy) {
            this.executedBy = executedBy;
            return this;
        }

        public Builder steps(List<JobStepExecutionRecord> steps) {
            this.steps = steps != null ? steps : new ArrayList<>();
            return this;
        }

        public Builder createdAt(LocalDateTime createdAt) {
            this.createdAt = createdAt;
            return this;
        }

        public JobExecutionRecord build() {
            return new JobExecutionRecord(id, executionId, jobDefinition, triggerType, status,
                    startTime, endTime, durationMs, runtimeParameters, exitCode, exitMessage,
                    executedBy, steps, createdAt);
        }
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getExecutionId() {
        return executionId;
    }

    public void setExecutionId(String executionId) {
        this.executionId = executionId;
    }

    public JobDefinition getJobDefinition() {
        return jobDefinition;
    }

    public void setJobDefinition(JobDefinition jobDefinition) {
        this.jobDefinition = jobDefinition;
    }

    public TriggerType getTriggerType() {
        return triggerType;
    }

    public void setTriggerType(TriggerType triggerType) {
        this.triggerType = triggerType;
    }

    public ExecutionStatus getStatus() {
        return status;
    }

    public void setStatus(ExecutionStatus status) {
        this.status = status;
    }

    public LocalDateTime getStartTime() {
        return startTime;
    }

    public void setStartTime(LocalDateTime startTime) {
        this.startTime = startTime;
    }

    public LocalDateTime getEndTime() {
        return endTime;
    }

    public void setEndTime(LocalDateTime endTime) {
        this.endTime = endTime;
    }

    public Long getDurationMs() {
        return durationMs;
    }

    public void setDurationMs(Long durationMs) {
        this.durationMs = durationMs;
    }

    public String getRuntimeParameters() {
        return runtimeParameters;
    }

    public void setRuntimeParameters(String runtimeParameters) {
        this.runtimeParameters = runtimeParameters;
    }

    public Integer getExitCode() {
        return exitCode;
    }

    public void setExitCode(Integer exitCode) {
        this.exitCode = exitCode;
    }

    public String getExitMessage() {
        return exitMessage;
    }

    public void setExitMessage(String exitMessage) {
        this.exitMessage = exitMessage;
    }

    public String getExecutedBy() {
        return executedBy;
    }

    public void setExecutedBy(String executedBy) {
        this.executedBy = executedBy;
    }

    public List<JobStepExecutionRecord> getSteps() {
        return steps;
    }

    public void setSteps(List<JobStepExecutionRecord> steps) {
        this.steps = steps;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
