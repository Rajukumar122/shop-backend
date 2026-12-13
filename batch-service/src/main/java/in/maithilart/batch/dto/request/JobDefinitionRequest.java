package in.maithilart.batch.dto.request;

import in.maithilart.batch.constant.DataSourceMode;
import in.maithilart.batch.constant.ExecutionMode;
import in.maithilart.batch.constant.JobType;
import in.maithilart.batch.constant.QueryType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.List;
import java.util.Map;

public class JobDefinitionRequest {

    @NotBlank(message = "jobCode is required")
    private String jobCode;

    @NotBlank(message = "jobName is required")
    private String jobName;

    @NotNull(message = "jobType is required (QUERY_JOB or BEAN_JOB)")
    private JobType jobType;

    // Multi-DB & Multi-Schema
    private DataSourceMode datasourceMode = DataSourceMode.PRIMARY_DB;
    private String targetSchema;
    private Long targetDataSourceId;

    // QUERY_JOB attributes
    // 1. Raw unprocessed SQL with ?1, ?2 placeholders
    private String rawQuerySql;

    // 2. Positional parameters for ?1, ?2, ?3...
    private List<Object> positionalParameters;
    private Map<Integer, Object> indexedParameters;

    // Fallback/Direct SQL if rawQuerySql is omitted
    private String querySql;

    // Query Engine controls
    private Boolean verifyBeforeSave = true;
    private Boolean strictVerification = false; // If true, aborts save if dry-run verification fails

    private QueryType queryType = QueryType.BATCH_UPDATE;
    private String targetWriteTable;
    private Integer chunkSize = 500;

    // BEAN_JOB attributes
    private ExecutionMode executionMode = ExecutionMode.REMOTE_HTTP;
    private String beanName;
    private String methodName;
    private String targetEndpoint;
    private String httpMethod = "POST";

    // Controls
    private Integer retryLimit = 3;
    private Integer timeoutSeconds = 300;
    private String status = "ACTIVE";
    private String description;

    // Optional default parameters
    private Map<String, Object> defaultParameters;

    // Optional schedule
    private JobScheduleRequest schedule;

    public JobDefinitionRequest() {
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

    public String getRawQuerySql() {
        return rawQuerySql;
    }

    public void setRawQuerySql(String rawQuerySql) {
        this.rawQuerySql = rawQuerySql;
    }

    public List<Object> getPositionalParameters() {
        return positionalParameters;
    }

    public void setPositionalParameters(List<Object> positionalParameters) {
        this.positionalParameters = positionalParameters;
    }

    public Map<Integer, Object> getIndexedParameters() {
        return indexedParameters;
    }

    public void setIndexedParameters(Map<Integer, Object> indexedParameters) {
        this.indexedParameters = indexedParameters;
    }

    public String getQuerySql() {
        return querySql;
    }

    public void setQuerySql(String querySql) {
        this.querySql = querySql;
    }

    public Boolean getVerifyBeforeSave() {
        return verifyBeforeSave;
    }

    public void setVerifyBeforeSave(Boolean verifyBeforeSave) {
        this.verifyBeforeSave = verifyBeforeSave;
    }

    public Boolean getStrictVerification() {
        return strictVerification;
    }

    public void setStrictVerification(Boolean strictVerification) {
        this.strictVerification = strictVerification;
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

    public Map<String, Object> getDefaultParameters() {
        return defaultParameters;
    }

    public void setDefaultParameters(Map<String, Object> defaultParameters) {
        this.defaultParameters = defaultParameters;
    }

    public JobScheduleRequest getSchedule() {
        return schedule;
    }

    public void setSchedule(JobScheduleRequest schedule) {
        this.schedule = schedule;
    }
}
