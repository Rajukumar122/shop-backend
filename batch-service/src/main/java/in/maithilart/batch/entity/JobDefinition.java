package in.maithilart.batch.entity;

import in.maithilart.batch.constant.DataSourceMode;
import in.maithilart.batch.constant.ExecutionMode;
import in.maithilart.batch.constant.JobType;
import in.maithilart.batch.constant.QueryType;
import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "batch_job_definition", schema = "batch_schema")
public class JobDefinition {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "job_code", nullable = false, unique = true, length = 100)
    private String jobCode;

    @Column(name = "job_name", nullable = false, length = 200)
    private String jobName;

    @Enumerated(EnumType.STRING)
    @Column(name = "job_type", nullable = false, length = 20)
    private JobType jobType;

    // --- Multi-DB & Multi-Schema Configuration ---
    @Enumerated(EnumType.STRING)
    @Column(name = "datasource_mode", length = 30)
    private DataSourceMode datasourceMode = DataSourceMode.PRIMARY_DB;

    @Column(name = "target_schema", length = 100)
    private String targetSchema; // e.g. "order_schema", "product_schema"

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "target_datasource_id")
    private DataSourceRegistry targetDataSource;

    // --- QUERY_JOB Specific Fields ---
    // 1. Raw query written by user with ?1, ?2 placeholders
    @Column(name = "raw_query_sql", columnDefinition = "TEXT")
    private String rawQuerySql;

    // 2. Input parameter values stored as JSON
    @Column(name = "query_parameters_input", columnDefinition = "TEXT")
    private String queryParametersInput;

    // 3. Processed/Compiled executable query produced by QueryCreatorEngine
    @Column(name = "processed_query_sql", columnDefinition = "TEXT")
    private String processedQuerySql;

    // Synced alias for processedQuerySql
    @Column(name = "query_sql", columnDefinition = "TEXT")
    private String querySql;

    // 4. Verification tracking
    @Column(name = "is_verified")
    private Boolean isVerified = false;

    @Column(name = "verification_details", columnDefinition = "TEXT")
    private String verificationDetails;

    @Enumerated(EnumType.STRING)
    @Column(name = "query_type", length = 30)
    private QueryType queryType = QueryType.BATCH_UPDATE;

    @Column(name = "target_write_table", length = 150)
    private String targetWriteTable;

    @Column(name = "chunk_size")
    private Integer chunkSize = 500;

    // --- BEAN_JOB Specific Fields ---
    @Enumerated(EnumType.STRING)
    @Column(name = "execution_mode", length = 30)
    private ExecutionMode executionMode = ExecutionMode.REMOTE_HTTP;

    @Column(name = "bean_name", length = 100)
    private String beanName;

    @Column(name = "method_name", length = 100)
    private String methodName;

    @Column(name = "target_endpoint", columnDefinition = "TEXT")
    private String targetEndpoint;

    @Column(name = "http_method", length = 10)
    private String httpMethod = "POST";

    // --- Operational Controls ---
    @Column(name = "retry_limit")
    private Integer retryLimit = 3;

    @Column(name = "timeout_seconds")
    private Integer timeoutSeconds = 300;

    @Column(name = "status", length = 20)
    private String status = "ACTIVE";

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @OneToOne(mappedBy = "jobDefinition", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    private JobSchedule schedule;

    @OneToMany(mappedBy = "jobDefinition", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    private List<JobParameter> parameters = new ArrayList<>();

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    public JobDefinition() {
    }

    public JobDefinition(Long id, String jobCode, String jobName, JobType jobType,
                         DataSourceMode datasourceMode, String targetSchema, DataSourceRegistry targetDataSource,
                         String rawQuerySql, String queryParametersInput, String processedQuerySql,
                         String querySql, Boolean isVerified, String verificationDetails,
                         QueryType queryType, String targetWriteTable, Integer chunkSize,
                         ExecutionMode executionMode, String beanName, String methodName,
                         String targetEndpoint, String httpMethod, Integer retryLimit,
                         Integer timeoutSeconds, String status, String description,
                         JobSchedule schedule, List<JobParameter> parameters,
                         LocalDateTime createdAt, LocalDateTime updatedAt) {
        this.id = id;
        this.jobCode = jobCode;
        this.jobName = jobName;
        this.jobType = jobType;
        this.datasourceMode = datasourceMode != null ? datasourceMode : DataSourceMode.PRIMARY_DB;
        this.targetSchema = targetSchema;
        this.targetDataSource = targetDataSource;
        this.rawQuerySql = rawQuerySql;
        this.queryParametersInput = queryParametersInput;
        this.processedQuerySql = processedQuerySql;
        this.querySql = querySql;
        this.isVerified = isVerified != null ? isVerified : false;
        this.verificationDetails = verificationDetails;
        this.queryType = queryType != null ? queryType : QueryType.BATCH_UPDATE;
        this.targetWriteTable = targetWriteTable;
        this.chunkSize = chunkSize != null ? chunkSize : 500;
        this.executionMode = executionMode != null ? executionMode : ExecutionMode.REMOTE_HTTP;
        this.beanName = beanName;
        this.methodName = methodName;
        this.targetEndpoint = targetEndpoint;
        this.httpMethod = httpMethod != null ? httpMethod : "POST";
        this.retryLimit = retryLimit != null ? retryLimit : 3;
        this.timeoutSeconds = timeoutSeconds != null ? timeoutSeconds : 300;
        this.status = status != null ? status : "ACTIVE";
        this.description = description;
        this.schedule = schedule;
        this.parameters = parameters != null ? parameters : new ArrayList<>();
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public void setSchedule(JobSchedule schedule) {
        this.schedule = schedule;
        if (schedule != null) {
            schedule.setJobDefinition(this);
        }
    }

    public void addParameter(JobParameter parameter) {
        if (this.parameters == null) {
            this.parameters = new ArrayList<>();
        }
        this.parameters.add(parameter);
        parameter.setJobDefinition(this);
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private Long id;
        private String jobCode;
        private String jobName;
        private JobType jobType;
        private DataSourceMode datasourceMode = DataSourceMode.PRIMARY_DB;
        private String targetSchema;
        private DataSourceRegistry targetDataSource;
        private String rawQuerySql;
        private String queryParametersInput;
        private String processedQuerySql;
        private String querySql;
        private Boolean isVerified = false;
        private String verificationDetails;
        private QueryType queryType = QueryType.BATCH_UPDATE;
        private String targetWriteTable;
        private Integer chunkSize = 500;
        private ExecutionMode executionMode = ExecutionMode.REMOTE_HTTP;
        private String beanName;
        private String methodName;
        private String targetEndpoint;
        private String httpMethod = "POST";
        private Integer retryLimit = 3;
        private Integer timeoutSeconds = 300;
        private String status = "ACTIVE";
        private String description;
        private JobSchedule schedule;
        private List<JobParameter> parameters = new ArrayList<>();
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

        public Builder targetDataSource(DataSourceRegistry targetDataSource) {
            this.targetDataSource = targetDataSource;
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

        public Builder querySql(String querySql) {
            this.querySql = querySql;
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

        public Builder schedule(JobSchedule schedule) {
            this.schedule = schedule;
            return this;
        }

        public Builder parameters(List<JobParameter> parameters) {
            this.parameters = parameters != null ? parameters : new ArrayList<>();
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

        public JobDefinition build() {
            return new JobDefinition(id, jobCode, jobName, jobType,
                    datasourceMode, targetSchema, targetDataSource,
                    rawQuerySql, queryParametersInput, processedQuerySql,
                    querySql, isVerified, verificationDetails,
                    queryType, targetWriteTable, chunkSize,
                    executionMode, beanName, methodName,
                    targetEndpoint, httpMethod, retryLimit,
                    timeoutSeconds, status, description,
                    schedule, parameters, createdAt, updatedAt);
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

    public DataSourceRegistry getTargetDataSource() {
        return targetDataSource;
    }

    public void setTargetDataSource(DataSourceRegistry targetDataSource) {
        this.targetDataSource = targetDataSource;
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

    public String getQuerySql() {
        return querySql;
    }

    public void setQuerySql(String querySql) {
        this.querySql = querySql;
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

    public JobSchedule getSchedule() {
        return schedule;
    }

    public List<JobParameter> getParameters() {
        return parameters;
    }

    public void setParameters(List<JobParameter> parameters) {
        this.parameters = parameters;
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
