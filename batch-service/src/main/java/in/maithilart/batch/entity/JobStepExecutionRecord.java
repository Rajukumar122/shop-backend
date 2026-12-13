package in.maithilart.batch.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "batch_job_step_execution", schema = "batch_schema")
public class JobStepExecutionRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "job_execution_id", nullable = false)
    private JobExecutionRecord jobExecution;

    @Column(name = "step_name", nullable = false, length = 150)
    private String stepName;

    @Column(name = "status", nullable = false, length = 20)
    private String status;

    @Column(name = "read_count")
    private Long readCount = 0L;

    @Column(name = "write_count")
    private Long writeCount = 0L;

    @Column(name = "filter_count")
    private Long filterCount = 0L;

    @Column(name = "skip_count")
    private Long skipCount = 0L;

    @Column(name = "start_time")
    private LocalDateTime startTime;

    @Column(name = "end_time")
    private LocalDateTime endTime;

    @Column(name = "error_details", columnDefinition = "TEXT")
    private String errorDetails;

    public JobStepExecutionRecord() {
    }

    public JobStepExecutionRecord(Long id, JobExecutionRecord jobExecution, String stepName, String status,
                                  Long readCount, Long writeCount, Long filterCount, Long skipCount,
                                  LocalDateTime startTime, LocalDateTime endTime, String errorDetails) {
        this.id = id;
        this.jobExecution = jobExecution;
        this.stepName = stepName;
        this.status = status;
        this.readCount = readCount != null ? readCount : 0L;
        this.writeCount = writeCount != null ? writeCount : 0L;
        this.filterCount = filterCount != null ? filterCount : 0L;
        this.skipCount = skipCount != null ? skipCount : 0L;
        this.startTime = startTime;
        this.endTime = endTime;
        this.errorDetails = errorDetails;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private Long id;
        private JobExecutionRecord jobExecution;
        private String stepName;
        private String status;
        private Long readCount = 0L;
        private Long writeCount = 0L;
        private Long filterCount = 0L;
        private Long skipCount = 0L;
        private LocalDateTime startTime;
        private LocalDateTime endTime;
        private String errorDetails;

        public Builder id(Long id) {
            this.id = id;
            return this;
        }

        public Builder jobExecution(JobExecutionRecord jobExecution) {
            this.jobExecution = jobExecution;
            return this;
        }

        public Builder stepName(String stepName) {
            this.stepName = stepName;
            return this;
        }

        public Builder status(String status) {
            this.status = status;
            return this;
        }

        public Builder readCount(Long readCount) {
            this.readCount = readCount;
            return this;
        }

        public Builder writeCount(Long writeCount) {
            this.writeCount = writeCount;
            return this;
        }

        public Builder filterCount(Long filterCount) {
            this.filterCount = filterCount;
            return this;
        }

        public Builder skipCount(Long skipCount) {
            this.skipCount = skipCount;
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

        public Builder errorDetails(String errorDetails) {
            this.errorDetails = errorDetails;
            return this;
        }

        public JobStepExecutionRecord build() {
            return new JobStepExecutionRecord(id, jobExecution, stepName, status,
                    readCount, writeCount, filterCount, skipCount, startTime, endTime, errorDetails);
        }
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public JobExecutionRecord getJobExecution() {
        return jobExecution;
    }

    public void setJobExecution(JobExecutionRecord jobExecution) {
        this.jobExecution = jobExecution;
    }

    public String getStepName() {
        return stepName;
    }

    public void setStepName(String stepName) {
        this.stepName = stepName;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Long getReadCount() {
        return readCount;
    }

    public void setReadCount(Long readCount) {
        this.readCount = readCount;
    }

    public Long getWriteCount() {
        return writeCount;
    }

    public void setWriteCount(Long writeCount) {
        this.writeCount = writeCount;
    }

    public Long getFilterCount() {
        return filterCount;
    }

    public void setFilterCount(Long filterCount) {
        this.filterCount = filterCount;
    }

    public Long getSkipCount() {
        return skipCount;
    }

    public void setSkipCount(Long skipCount) {
        this.skipCount = skipCount;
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

    public String getErrorDetails() {
        return errorDetails;
    }

    public void setErrorDetails(String errorDetails) {
        this.errorDetails = errorDetails;
    }
}
