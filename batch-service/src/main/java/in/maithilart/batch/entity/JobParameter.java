package in.maithilart.batch.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "batch_job_parameter", schema = "batch_schema")
public class JobParameter {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "job_definition_id", nullable = false)
    private JobDefinition jobDefinition;

    @Column(name = "param_key", nullable = false, length = 100)
    private String paramKey;

    @Column(name = "param_value", columnDefinition = "TEXT")
    private String paramValue;

    @Column(name = "param_type", length = 20)
    private String paramType = "STRING"; // STRING, NUMBER, DATE, BOOLEAN, JSON

    @Column(name = "is_required")
    private Boolean isRequired = false;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    public JobParameter() {
    }

    public JobParameter(Long id, JobDefinition jobDefinition, String paramKey, String paramValue,
                        String paramType, Boolean isRequired, String description) {
        this.id = id;
        this.jobDefinition = jobDefinition;
        this.paramKey = paramKey;
        this.paramValue = paramValue;
        this.paramType = paramType != null ? paramType : "STRING";
        this.isRequired = isRequired != null ? isRequired : false;
        this.description = description;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private Long id;
        private JobDefinition jobDefinition;
        private String paramKey;
        private String paramValue;
        private String paramType = "STRING";
        private Boolean isRequired = false;
        private String description;

        public Builder id(Long id) {
            this.id = id;
            return this;
        }

        public Builder jobDefinition(JobDefinition jobDefinition) {
            this.jobDefinition = jobDefinition;
            return this;
        }

        public Builder paramKey(String paramKey) {
            this.paramKey = paramKey;
            return this;
        }

        public Builder paramValue(String paramValue) {
            this.paramValue = paramValue;
            return this;
        }

        public Builder paramType(String paramType) {
            this.paramType = paramType;
            return this;
        }

        public Builder isRequired(Boolean isRequired) {
            this.isRequired = isRequired;
            return this;
        }

        public Builder description(String description) {
            this.description = description;
            return this;
        }

        public JobParameter build() {
            return new JobParameter(id, jobDefinition, paramKey, paramValue, paramType, isRequired, description);
        }
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public JobDefinition getJobDefinition() {
        return jobDefinition;
    }

    public void setJobDefinition(JobDefinition jobDefinition) {
        this.jobDefinition = jobDefinition;
    }

    public String getParamKey() {
        return paramKey;
    }

    public void setParamKey(String paramKey) {
        this.paramKey = paramKey;
    }

    public String getParamValue() {
        return paramValue;
    }

    public void setParamValue(String paramValue) {
        this.paramValue = paramValue;
    }

    public String getParamType() {
        return paramType;
    }

    public void setParamType(String paramType) {
        this.paramType = paramType;
    }

    public Boolean getIsRequired() {
        return isRequired;
    }

    public Boolean isRequired() {
        return isRequired;
    }

    public void setIsRequired(Boolean isRequired) {
        this.isRequired = isRequired;
    }

    public void setRequired(Boolean isRequired) {
        this.isRequired = isRequired;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }
}
