package in.maithilart.batch.dto.request;

import jakarta.validation.constraints.NotBlank;
import java.time.LocalDateTime;

public class JobScheduleRequest {

    @NotBlank(message = "cronExpression is required")
    private String cronExpression;

    private String timeZone = "UTC";
    private Boolean isEnabled = true;
    private LocalDateTime startDate;
    private LocalDateTime endDate;

    public JobScheduleRequest() {
    }

    public JobScheduleRequest(String cronExpression, String timeZone, Boolean isEnabled,
                              LocalDateTime startDate, LocalDateTime endDate) {
        this.cronExpression = cronExpression;
        this.timeZone = timeZone != null ? timeZone : "UTC";
        this.isEnabled = isEnabled != null ? isEnabled : true;
        this.startDate = startDate;
        this.endDate = endDate;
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
}
