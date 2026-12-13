package in.maithilart.batch.dto.response;

import java.time.LocalDateTime;

public class JobScheduleResponse {

    private Long id;
    private Long jobDefinitionId;
    private String cronExpression;
    private String timeZone;
    private Boolean isEnabled;
    private LocalDateTime startDate;
    private LocalDateTime endDate;
    private LocalDateTime lastRunAt;
    private LocalDateTime nextRunAt;

    public JobScheduleResponse() {
    }

    public JobScheduleResponse(Long id, Long jobDefinitionId, String cronExpression, String timeZone,
                               Boolean isEnabled, LocalDateTime startDate, LocalDateTime endDate,
                               LocalDateTime lastRunAt, LocalDateTime nextRunAt) {
        this.id = id;
        this.jobDefinitionId = jobDefinitionId;
        this.cronExpression = cronExpression;
        this.timeZone = timeZone;
        this.isEnabled = isEnabled;
        this.startDate = startDate;
        this.endDate = endDate;
        this.lastRunAt = lastRunAt;
        this.nextRunAt = nextRunAt;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private Long id;
        private Long jobDefinitionId;
        private String cronExpression;
        private String timeZone;
        private Boolean isEnabled;
        private LocalDateTime startDate;
        private LocalDateTime endDate;
        private LocalDateTime lastRunAt;
        private LocalDateTime nextRunAt;

        public Builder id(Long id) {
            this.id = id;
            return this;
        }

        public Builder jobDefinitionId(Long jobDefinitionId) {
            this.jobDefinitionId = jobDefinitionId;
            return this;
        }

        public Builder cronExpression(String cronExpression) {
            this.cronExpression = cronExpression;
            return this;
        }

        public Builder timeZone(String timeZone) {
            this.timeZone = timeZone;
            return this;
        }

        public Builder isEnabled(Boolean isEnabled) {
            this.isEnabled = isEnabled;
            return this;
        }

        public Builder startDate(LocalDateTime startDate) {
            this.startDate = startDate;
            return this;
        }

        public Builder endDate(LocalDateTime endDate) {
            this.endDate = endDate;
            return this;
        }

        public Builder lastRunAt(LocalDateTime lastRunAt) {
            this.lastRunAt = lastRunAt;
            return this;
        }

        public Builder nextRunAt(LocalDateTime nextRunAt) {
            this.nextRunAt = nextRunAt;
            return this;
        }

        public JobScheduleResponse build() {
            return new JobScheduleResponse(id, jobDefinitionId, cronExpression, timeZone,
                    isEnabled, startDate, endDate, lastRunAt, nextRunAt);
        }
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getJobDefinitionId() {
        return jobDefinitionId;
    }

    public void setJobDefinitionId(Long jobDefinitionId) {
        this.jobDefinitionId = jobDefinitionId;
    }

    public String getCronExpression() {
        return cronExpression;
    }

    public void setCronExpression(String cronExpression) {
        this.cronExpression = cronExpression;
    }

    public String getTimeZone() {
        return timeZone;
    }

    public void setTimeZone(String timeZone) {
        this.timeZone = timeZone;
    }

    public Boolean getIsEnabled() {
        return isEnabled;
    }

    public Boolean isEnabled() {
        return isEnabled;
    }

    public void setIsEnabled(Boolean isEnabled) {
        this.isEnabled = isEnabled;
    }

    public void setEnabled(Boolean isEnabled) {
        this.isEnabled = isEnabled;
    }

    public LocalDateTime getStartDate() {
        return startDate;
    }

    public void setStartDate(LocalDateTime startDate) {
        this.startDate = startDate;
    }

    public LocalDateTime getEndDate() {
        return endDate;
    }

    public void setEndDate(LocalDateTime endDate) {
        this.endDate = endDate;
    }

    public LocalDateTime getLastRunAt() {
        return lastRunAt;
    }

    public void setLastRunAt(LocalDateTime lastRunAt) {
        this.lastRunAt = lastRunAt;
    }

    public LocalDateTime getNextRunAt() {
        return nextRunAt;
    }

    public void setNextRunAt(LocalDateTime nextRunAt) {
        this.nextRunAt = nextRunAt;
    }
}
