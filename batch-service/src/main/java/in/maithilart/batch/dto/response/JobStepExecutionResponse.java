package in.maithilart.batch.dto.response;

import java.time.LocalDateTime;

public class JobStepExecutionResponse {

    private Long id;
    private String stepName;
    private String status;
    private Long readCount;
    private Long writeCount;
    private Long filterCount;
    private Long skipCount;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private String errorDetails;

    public JobStepExecutionResponse() {
    }

    public JobStepExecutionResponse(Long id, String stepName, String status, Long readCount,
                                    Long writeCount, Long filterCount, Long skipCount,
                                    LocalDateTime startTime, LocalDateTime endTime, String errorDetails) {
        this.id = id;
        this.stepName = stepName;
        this.status = status;
        this.readCount = readCount;
        this.writeCount = writeCount;
        this.filterCount = filterCount;
        this.skipCount = skipCount;
        this.startTime = startTime;
        this.endTime = endTime;
        this.errorDetails = errorDetails;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private Long id;
        private String stepName;
        private String status;
        private Long readCount;
        private Long writeCount;
        private Long filterCount;
        private Long skipCount;
        private LocalDateTime startTime;
        private LocalDateTime endTime;
        private String errorDetails;

        public Builder id(Long id) {
            this.id = id;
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

        public JobStepExecutionResponse build() {
            return new JobStepExecutionResponse(id, stepName, status, readCount,
                    writeCount, filterCount, skipCount, startTime, endTime, errorDetails);
        }
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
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
