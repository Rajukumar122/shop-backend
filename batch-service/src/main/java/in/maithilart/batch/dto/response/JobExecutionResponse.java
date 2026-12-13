package in.maithilart.batch.dto.response;

import in.maithilart.batch.constant.ExecutionStatus;
import in.maithilart.batch.constant.TriggerType;

import java.time.LocalDateTime;
import java.util.List;

public class JobExecutionResponse {

    private Long id;
    private String executionId;
    private Long jobDefinitionId;
    private String jobCode;
    private String jobName;
    private TriggerType triggerType;
    private ExecutionStatus status;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private Long durationMs;
    private String runtimeParameters;
    private Integer exitCode;
    private String exitMessage;
    private String executedBy;
    private List<JobStepExecutionResponse> steps;
    private LocalDateTime createdAt;

    public JobExecutionResponse() {
    }

    public JobExecutionResponse(Long id, String executionId, Long jobDefinitionId, String jobCode,
                                String jobName, TriggerType triggerType, ExecutionStatus status,
                                LocalDateTime startTime, LocalDateTime endTime, Long durationMs,
                                String runtimeParameters, Integer exitCode, String exitMessage,
                                String executedBy, List<JobStepExecutionResponse> steps,
                                LocalDateTime createdAt) {
        this.id = id;
        this.executionId = executionId;
        this.jobDefinitionId = jobDefinitionId;
        this.jobCode = jobCode;
        this.jobName = jobName;
        this.triggerType = triggerType;
        this.status = status;
        this.startTime = startTime;
        this.endTime = endTime;
        this.durationMs = durationMs;
        this.runtimeParameters = runtimeParameters;
        this.exitCode = exitCode;
        this.exitMessage = exitMessage;
        this.executedBy = executedBy;
        this.steps = steps;
        this.createdAt = createdAt;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private Long id;
        private String executionId;
        private Long jobDefinitionId;
        private String jobCode;
        private String jobName;
        private TriggerType triggerType;
        private ExecutionStatus status;
        private LocalDateTime startTime;
        private LocalDateTime endTime;
        private Long durationMs;
        private String runtimeParameters;
        private Integer exitCode;
        private String exitMessage;
        private String executedBy;
        private List<JobStepExecutionResponse> steps;
        private LocalDateTime createdAt;

        public Builder id(Long id) {
            this.id = id;
            return this;
        }

        public Builder executionId(String executionId) {
            this.executionId = executionId;
            return this;
        }

        public Builder jobDefinitionId(Long jobDefinitionId) {
            this.jobDefinitionId = jobDefinitionId;
            return this;
        }

        public Builder jobCode(String jobCode) {
            this.jobCode = jobCode;
            return this;
        }

        public Builder jobName(String jobName) {
            this.jobName = jobName;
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

        public Builder steps(List<JobStepExecutionResponse> steps) {
            this.steps = steps;
            return this;
        }

        public Builder createdAt(LocalDateTime createdAt) {
            this.createdAt = createdAt;
            return this;
        }

        public JobExecutionResponse build() {
            return new JobExecutionResponse(id, executionId, jobDefinitionId, jobCode,
                    jobName, triggerType, status, startTime, endTime, durationMs,
                    runtimeParameters, exitCode, exitMessage, executedBy, steps, createdAt);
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

    public Long getJobDefinitionId() {
        return jobDefinitionId;
    }

    public void setJobDefinitionId(Long jobDefinitionId) {
        this.jobDefinitionId = jobDefinitionId;
    }

    public String getJobCode() {
        return jobCode;
    }

    public void setJobCode(String jobCode) {
        this.jobCode = jobCode;
    }

    public String getJobName() {
        return jobName;
    }

    public void setJobName(String jobName) {
        this.jobName = jobName;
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

    public List<JobStepExecutionResponse> getSteps() {
        return steps;
    }

    public void setSteps(List<JobStepExecutionResponse> steps) {
        this.steps = steps;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
