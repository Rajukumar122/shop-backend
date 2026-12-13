package in.maithilart.batch.dto.response;

import in.maithilart.batch.constant.DataSourceMode;
import in.maithilart.batch.constant.ExecutionMode;
import in.maithilart.batch.constant.JobType;
import in.maithilart.batch.constant.QueryType;

import java.time.LocalDateTime;
import java.util.Map;

public class JobDefinitionResponse {

    private Long id;
    private String jobCode;
    private String jobName;
    private JobType jobType;

    // Multi-DB & Multi-Schema
    private DataSourceMode datasourceMode;
    private String targetSchema;
    private Long targetDataSourceId;
    private String targetDataSourceCode;

    // QUERY_JOB Data Transparency
    private String rawQuerySql;
    private String queryParametersInput;
    private String processedQuerySql;
    private Boolean isVerified;
    private String verificationDetails;

    private QueryType queryType;
    private String targetWriteTable;
    private Integer chunkSize;

    // BEAN_JOB
    private ExecutionMode executionMode;
    private String beanName;
    private String methodName;
    private String targetEndpoint;
    private String httpMethod;

    private Integer retryLimit;
    private Integer timeoutSeconds;
    private String status;
    private String description;

    private Map<String, String> defaultParameters;
    private JobScheduleResponse schedule;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public JobDefinitionResponse() {
    }

    public JobDefinitionResponse(Long id, String jobCode, String jobName, JobType jobType,
                                 DataSourceMode datasourceMode, String targetSchema, Long targetDataSourceId,
                                 String targetDataSourceCode, String rawQuerySql, String queryParametersInput,
                                 String processedQuerySql, Boolean isVerified, String verificationDetails,
                                 QueryType queryType, String targetWriteTable, Integer chunkSize,
                                 ExecutionMode executionMode, String beanName, String methodName,
                                 String targetEndpoint, String httpMethod, Integer retryLimit,
                                 Integer timeoutSeconds, String status, String description,
                                 Map<String, String> defaultParameters, JobScheduleResponse schedule,
                                 LocalDateTime createdAt, LocalDateTime updatedAt) {
        this.id = id;
        this.jobCode = jobCode;
        this.jobName = jobName;
        this.jobType = jobType;
        this.datasourceMode = datasourceMode;
        this.targetSchema = targetSchema;
        this.targetDataSourceId = targetDataSourceId;
        this.targetDataSourceCode = targetDataSourceCode;
        this.rawQuerySql = rawQuerySql;
        this.queryParametersInput = queryParametersInput;
        this.processedQuerySql = processedQuerySql;
        this.isVerified = isVerified;
        this.verificationDetails = verificationDetails;
        this.queryType = queryType;
        this.targetWriteTable = targetWriteTable;
        this.chunkSize = chunkSize;
        this.executionMode = executionMode;
        this.beanName = beanName;
        this.methodName = methodName;
        this.targetEndpoint = targetEndpoint;
        this.httpMethod = httpMethod;
        this.retryLimit = retryLimit;
        this.timeoutSeconds = timeoutSeconds;
        this.status = status;
        this.description = description;
        this.defaultParameters = defaultParameters;
        this.schedule = schedule;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private Long id;
        private String jobCode;
        private String jobName;
        private JobType jobType;
        private DataSourceMode datasourceMode;
        private String targetSchema;
        private Long targetDataSourceId;
        private String targetDataSourceCode;
        private String rawQuerySql;
        private String queryParametersInput;
        private String processedQuerySql;
        private Boolean isVerified;
        private String verificationDetails;
        private QueryType queryType;
        private String targetWriteTable;
        private Integer chunkSize;
        private ExecutionMode executionMode;
        private String beanName;
        private String methodName;
        private String targetEndpoint;
        private String httpMethod;
        private Integer retryLimit;
        private Integer timeoutSeconds;
        private String status;
        private String description;
        private Map<String, String> defaultParameters;
        private JobScheduleResponse schedule;
        private LocalDateTime createdAt;
        private LocalDateTime updatedAt;

        public Builder id(Long id) {
            this.id = id;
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

        public Builder jobType(JobType jobType) {
            this.jobType = jobType;
            return this;
        }

        public Builder datasourceMode(DataSourceMode datasourceMode) {
            this.datasourceMode = datasourceMode;
            return this;
        }

        public Builder targetSchema(String targetSchema) {
            this.targetSchema = targetSchema;
            return this;
        }

        public Builder targetDataSourceId(Long targetDataSourceId) {
            this.targetDataSourceId = targetDataSourceId;
            return this;
        }

        public Builder targetDataSourceCode(String targetDataSourceCode) {
            this.targetDataSourceCode = targetDataSourceCode;
            return this;
        }

        public Builder rawQuerySql(String rawQuerySql) {
            this.rawQuerySql = rawQuerySql;
            return this;
        }

        public Builder queryParametersInput(String queryParametersInput) {
            this.queryParametersInput = queryParametersInput;
            return this;
        }

        public Builder processedQuerySql(String processedQuerySql) {
            this.processedQuerySql = processedQuerySql;
            return this;
        }

        public Builder isVerified(Boolean isVerified) {
            this.isVerified = isVerified;
            return this;
        }

        public Builder verificationDetails(String verificationDetails) {
            this.verificationDetails = verificationDetails;
            return this;
        }

        public Builder queryType(QueryType queryType) {
            this.queryType = queryType;
            return this;
        }

        public Builder targetWriteTable(String targetWriteTable) {
            this.targetWriteTable = targetWriteTable;
            return this;
        }

        public Builder chunkSize(Integer chunkSize) {
            this.chunkSize = chunkSize;
            return this;
        }

        public Builder executionMode(ExecutionMode executionMode) {
            this.executionMode = executionMode;
            return this;
        }

        public Builder beanName(String beanName) {
            this.beanName = beanName;
            return this;
        }

        public Builder methodName(String methodName) {
            this.methodName = methodName;
            return this;
        }

        public Builder targetEndpoint(String targetEndpoint) {
            this.targetEndpoint = targetEndpoint;
            return this;
        }

        public Builder httpMethod(String httpMethod) {
            this.httpMethod = httpMethod;
            return this;
        }

        public Builder retryLimit(Integer retryLimit) {
            this.retryLimit = retryLimit;
            return this;
        }

        public Builder timeoutSeconds(Integer timeoutSeconds) {
            this.timeoutSeconds = timeoutSeconds;
            return this;
        }

        public Builder status(String status) {
            this.status = status;
            return this;
        }

        public Builder description(String description) {
            this.description = description;
            return this;
        }

        public Builder defaultParameters(Map<String, String> defaultParameters) {
            this.defaultParameters = defaultParameters;
            return this;
        }

        public Builder schedule(JobScheduleResponse schedule) {
            this.schedule = schedule;
            return this;
        }

        public Builder createdAt(LocalDateTime createdAt) {
            this.createdAt = createdAt;
            return this;
        }

        public Builder updatedAt(LocalDateTime updatedAt) {
            this.updatedAt = updatedAt;
            return this;
        }

        public JobDefinitionResponse build() {
            return new JobDefinitionResponse(id, jobCode, jobName, jobType, datasourceMode,
                    targetSchema, targetDataSourceId, targetDataSourceCode, rawQuerySql,
                    queryParametersInput, processedQuerySql, isVerified, verificationDetails,
                    queryType, targetWriteTable, chunkSize, executionMode, beanName,
                    methodName, targetEndpoint, httpMethod, retryLimit, timeoutSeconds,
                    status, description, defaultParameters, schedule, createdAt, updatedAt);
        }
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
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

    public JobType getJobType() {
        return jobType;
    }

    public void setJobType(JobType jobType) {
        this.jobType = jobType;
    }

    public DataSourceMode getDatasourceMode() {
        return datasourceMode;
    }

    public void setDatasourceMode(DataSourceMode datasourceMode) {
        this.datasourceMode = datasourceMode;
    }

    public String getTargetSchema() {
        return targetSchema;
    }

    public void setTargetSchema(String targetSchema) {
        this.targetSchema = targetSchema;
    }

    public Long getTargetDataSourceId() {
        return targetDataSourceId;
    }

    public void setTargetDataSourceId(Long targetDataSourceId) {
        this.targetDataSourceId = targetDataSourceId;
    }

    public String getTargetDataSourceCode() {
        return targetDataSourceCode;
    }

    public void setTargetDataSourceCode(String targetDataSourceCode) {
        this.targetDataSourceCode = targetDataSourceCode;
    }

    public String getRawQuerySql() {
        return rawQuerySql;
    }

    public void setRawQuerySql(String rawQuerySql) {
        this.rawQuerySql = rawQuerySql;
    }

    public String getQueryParametersInput() {
        return queryParametersInput;
    }

    public void setQueryParametersInput(String queryParametersInput) {
        this.queryParametersInput = queryParametersInput;
    }

    public String getProcessedQuerySql() {
        return processedQuerySql;
    }

    public void setProcessedQuerySql(String processedQuerySql) {
        this.processedQuerySql = processedQuerySql;
    }

    public Boolean getIsVerified() {
        return isVerified;
    }

    public Boolean isVerified() {
        return isVerified;
    }

    public void setIsVerified(Boolean isVerified) {
        this.isVerified = isVerified;
    }

    public void setVerified(Boolean isVerified) {
        this.isVerified = isVerified;
    }

    public String getVerificationDetails() {
        return verificationDetails;
    }

    public void setVerificationDetails(String verificationDetails) {
        this.verificationDetails = verificationDetails;
    }

    public QueryType getQueryType() {
        return queryType;
    }

    public void setQueryType(QueryType queryType) {
        this.queryType = queryType;
    }

    public String getTargetWriteTable() {
        return targetWriteTable;
    }

    public void setTargetWriteTable(String targetWriteTable) {
        this.targetWriteTable = targetWriteTable;
    }

    public Integer getChunkSize() {
        return chunkSize;
    }

    public void setChunkSize(Integer chunkSize) {
        this.chunkSize = chunkSize;
    }

    public ExecutionMode getExecutionMode() {
        return executionMode;
    }

    public void setExecutionMode(ExecutionMode executionMode) {
        this.executionMode = executionMode;
    }

    public String getBeanName() {
        return beanName;
    }

    public void setBeanName(String beanName) {
        this.beanName = beanName;
    }

    public String getMethodName() {
        return methodName;
    }

    public void setMethodName(String methodName) {
        this.methodName = methodName;
    }

    public String getTargetEndpoint() {
        return targetEndpoint;
    }

    public void setTargetEndpoint(String targetEndpoint) {
        this.targetEndpoint = targetEndpoint;
    }

    public String getHttpMethod() {
        return httpMethod;
    }

    public void setHttpMethod(String httpMethod) {
        this.httpMethod = httpMethod;
    }

    public Integer getRetryLimit() {
        return retryLimit;
    }

    public void setRetryLimit(Integer retryLimit) {
        this.retryLimit = retryLimit;
    }

    public Integer getTimeoutSeconds() {
        return timeoutSeconds;
    }

    public void setTimeoutSeconds(Integer timeoutSeconds) {
        this.timeoutSeconds = timeoutSeconds;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Map<String, String> getDefaultParameters() {
        return defaultParameters;
    }

    public void setDefaultParameters(Map<String, String> defaultParameters) {
        this.defaultParameters = defaultParameters;
    }

    public JobScheduleResponse getSchedule() {
        return schedule;
    }

    public void setSchedule(JobScheduleResponse schedule) {
        this.schedule = schedule;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
