package in.maithilart.batch.service;

import in.maithilart.batch.constant.DataSourceMode;
import in.maithilart.batch.constant.ExecutionMode;
import in.maithilart.batch.constant.JobType;
import in.maithilart.batch.constant.QueryType;
import in.maithilart.batch.dto.request.JobDefinitionRequest;
import in.maithilart.batch.dto.request.JobScheduleRequest;
import in.maithilart.batch.dto.request.QueryVerificationRequest;
import in.maithilart.batch.dto.response.JobDefinitionResponse;
import in.maithilart.batch.dto.response.JobScheduleResponse;
import in.maithilart.batch.dto.response.QueryVerificationResponse;
import in.maithilart.batch.engine.QueryCreatorEngine;
import in.maithilart.batch.entity.DataSourceRegistry;
import in.maithilart.batch.entity.JobDefinition;
import in.maithilart.batch.entity.JobParameter;
import in.maithilart.batch.entity.JobSchedule;
import in.maithilart.batch.exception.BatchServiceException;
import in.maithilart.batch.exception.ResourceNotFoundException;
import in.maithilart.batch.repository.DataSourceRegistryRepository;
import in.maithilart.batch.repository.JobDefinitionRepository;
import in.maithilart.batch.repository.JobScheduleRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.Map;

@Service
public class JobDefinitionService {

    private static final Logger log = LoggerFactory.getLogger(JobDefinitionService.class);

    private final JobDefinitionRepository jobRepo;
    private final JobScheduleRepository scheduleRepo;
    private final DataSourceRegistryRepository dsRepo;
    private final DynamicSchedulerService schedulerService;
    private final QueryCreatorEngine queryEngine;

    public JobDefinitionService(JobDefinitionRepository jobRepo,
                                JobScheduleRepository scheduleRepo,
                                DataSourceRegistryRepository dsRepo,
                                DynamicSchedulerService schedulerService,
                                QueryCreatorEngine queryEngine) {
        this.jobRepo = jobRepo;
        this.scheduleRepo = scheduleRepo;
        this.dsRepo = dsRepo;
        this.schedulerService = schedulerService;
        this.queryEngine = queryEngine;
    }

    /**
     * Preview and verify a query without saving.
     */
    public QueryVerificationResponse verifyQuery(QueryVerificationRequest request) {
        return queryEngine.verifyQuery(request);
    }

    @Transactional
    public JobDefinitionResponse createJob(JobDefinitionRequest request) {
        log.info("Creating new Batch Job: code [{}], type [{}]", request.getJobCode(), request.getJobType());

        if (jobRepo.existsByJobCode(request.getJobCode())) {
            throw new BatchServiceException("Job with code '" + request.getJobCode() + "' already exists!");
        }

        DataSourceRegistry dsRegistry = null;
        if (request.getDatasourceMode() == DataSourceMode.EXTERNAL_DB && request.getTargetDataSourceId() != null) {
            dsRegistry = dsRepo.findById(request.getTargetDataSourceId())
                    .orElseThrow(() -> new ResourceNotFoundException("Target DataSource not found with ID: " + request.getTargetDataSourceId()));
        }

        String rawQuery = request.getRawQuerySql() != null ? request.getRawQuerySql() : request.getQuerySql();
        String processedQuery = rawQuery;
        String serializedParams = null;
        boolean isVerified = false;
        String verificationDetails = null;

        // Process QUERY_JOB through QueryCreatorEngine
        if (request.getJobType() == JobType.QUERY_JOB && rawQuery != null && !rawQuery.trim().isEmpty()) {
            processedQuery = queryEngine.compileQuery(rawQuery, request.getPositionalParameters(), request.getIndexedParameters());

            Object rawInputs = request.getPositionalParameters() != null ? request.getPositionalParameters() : request.getIndexedParameters();
            serializedParams = queryEngine.serializeParameters(rawInputs);

            if (Boolean.TRUE.equals(request.getVerifyBeforeSave())) {
                QueryVerificationRequest vReq = QueryVerificationRequest.builder()
                        .rawQuerySql(rawQuery)
                        .positionalParameters(request.getPositionalParameters())
                        .indexedParameters(request.getIndexedParameters())
                        .datasourceMode(request.getDatasourceMode())
                        .targetSchema(request.getTargetSchema())
                        .targetDataSourceId(request.getTargetDataSourceId())
                        .build();

                QueryVerificationResponse vResp = queryEngine.verifyQuery(vReq);
                isVerified = vResp.isValid();
                verificationDetails = vResp.getMessage() + (vResp.getExecutionPlan() != null ? "\nPlan:\n" + vResp.getExecutionPlan() : "");

                if (Boolean.TRUE.equals(request.getStrictVerification()) && !isVerified) {
                    throw new BatchServiceException("Strict Query Verification Failed: " + vResp.getMessage());
                }
            }
        }

        JobDefinition job = JobDefinition.builder()
                .jobCode(request.getJobCode().trim())
                .jobName(request.getJobName().trim())
                .jobType(request.getJobType())
                .datasourceMode(request.getDatasourceMode() != null ? request.getDatasourceMode() : DataSourceMode.PRIMARY_DB)
                .targetSchema(request.getTargetSchema())
                .targetDataSource(dsRegistry)
                .rawQuerySql(rawQuery)
                .queryParametersInput(serializedParams)
                .processedQuerySql(processedQuery)
                .querySql(processedQuery)
                .isVerified(isVerified)
                .verificationDetails(verificationDetails)
                .queryType(request.getQueryType())
                .targetWriteTable(request.getTargetWriteTable())
                .chunkSize(request.getChunkSize() != null ? request.getChunkSize() : 500)
                .executionMode(request.getExecutionMode())
                .beanName(request.getBeanName())
                .methodName(request.getMethodName())
                .targetEndpoint(request.getTargetEndpoint())
                .httpMethod(request.getHttpMethod() != null ? request.getHttpMethod() : "POST")
                .retryLimit(request.getRetryLimit() != null ? request.getRetryLimit() : 3)
                .timeoutSeconds(request.getTimeoutSeconds() != null ? request.getTimeoutSeconds() : 300)
                .status(request.getStatus() != null ? request.getStatus().toUpperCase() : "ACTIVE")
                .description(request.getDescription())
                .build();

        // Add parameters
        if (request.getDefaultParameters() != null) {
            for (Map.Entry<String, Object> entry : request.getDefaultParameters().entrySet()) {
                job.addParameter(JobParameter.builder()
                        .paramKey(entry.getKey())
                        .paramValue(entry.getValue() != null ? String.valueOf(entry.getValue()) : null)
                        .paramType("STRING")
                        .build());
            }
        }

        // Add schedule if specified
        if (request.getSchedule() != null && request.getSchedule().getCronExpression() != null) {
            JobScheduleRequest sReq = request.getSchedule();
            JobSchedule schedule = JobSchedule.builder()
                    .cronExpression(sReq.getCronExpression())
                    .timeZone(sReq.getTimeZone() != null ? sReq.getTimeZone() : "UTC")
                    .isEnabled(sReq.getIsEnabled() != null ? sReq.getIsEnabled() : true)
                    .startDate(sReq.getStartDate())
                    .endDate(sReq.getEndDate())
                    .build();
            job.setSchedule(schedule);
        }

        job = jobRepo.save(job);
        log.info("Saved JobDefinition with ID: {}, isVerified: {}", job.getId(), job.getIsVerified());

        if (job.getSchedule() != null && Boolean.TRUE.equals(job.getSchedule().getIsEnabled())) {
            schedulerService.scheduleJob(job.getSchedule());
        }

        return mapToResponse(job);
    }

    @Transactional
    public JobDefinitionResponse updateJob(Long id, JobDefinitionRequest request) {
        JobDefinition job = jobRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("JobDefinition not found with ID: " + id));

        String nextJobCode = request.getJobCode() != null ? request.getJobCode().trim() : job.getJobCode();
        if (!nextJobCode.equals(job.getJobCode()) && jobRepo.existsByJobCode(nextJobCode)) {
            throw new BatchServiceException("Job with code '" + nextJobCode + "' already exists!");
        }

        log.info("Updating JobDefinition [{}] (new code [{}])", job.getJobCode(), nextJobCode);

        job.setJobCode(nextJobCode);
        job.setJobName(request.getJobName().trim());
        job.setJobType(request.getJobType());
        DataSourceMode datasourceMode = request.getDatasourceMode() != null
                ? request.getDatasourceMode()
                : DataSourceMode.PRIMARY_DB;
        job.setDatasourceMode(datasourceMode);
        job.setTargetSchema(request.getTargetSchema());

        if (datasourceMode == DataSourceMode.EXTERNAL_DB && request.getTargetDataSourceId() != null) {
            DataSourceRegistry ds = dsRepo.findById(request.getTargetDataSourceId())
                    .orElseThrow(() -> new ResourceNotFoundException("DataSourceRegistry not found: " + request.getTargetDataSourceId()));
            job.setTargetDataSource(ds);
        } else {
            job.setTargetDataSource(null);
        }

        if (request.getJobType() == JobType.QUERY_JOB) {
            String rawQuery = request.getRawQuerySql() != null ? request.getRawQuerySql() : request.getQuerySql();
            if (rawQuery != null && !rawQuery.trim().isEmpty()) {
                String processedQuery = queryEngine.compileQuery(rawQuery, request.getPositionalParameters(), request.getIndexedParameters());
                Object rawInputs = request.getPositionalParameters() != null ? request.getPositionalParameters() : request.getIndexedParameters();

                job.setRawQuerySql(rawQuery);
                job.setQueryParametersInput(queryEngine.serializeParameters(rawInputs));
                job.setProcessedQuerySql(processedQuery);
                job.setQuerySql(processedQuery);

                if (Boolean.TRUE.equals(request.getVerifyBeforeSave())) {
                    QueryVerificationRequest vReq = QueryVerificationRequest.builder()
                            .rawQuerySql(rawQuery)
                            .positionalParameters(request.getPositionalParameters())
                            .indexedParameters(request.getIndexedParameters())
                            .datasourceMode(datasourceMode)
                            .targetSchema(request.getTargetSchema())
                            .targetDataSourceId(request.getTargetDataSourceId())
                            .build();

                    QueryVerificationResponse vResp = queryEngine.verifyQuery(vReq);
                    job.setIsVerified(vResp.isValid());
                    job.setVerificationDetails(vResp.getMessage() + (vResp.getExecutionPlan() != null ? "\nPlan:\n" + vResp.getExecutionPlan() : ""));

                    if (Boolean.TRUE.equals(request.getStrictVerification()) && !vResp.isValid()) {
                        throw new BatchServiceException("Strict Query Verification Failed: " + vResp.getMessage());
                    }
                } else {
                    job.setIsVerified(false);
                    job.setVerificationDetails(null);
                }
            }
        } else {
            job.setIsVerified(false);
            job.setVerificationDetails(null);
        }

        job.setQueryType(request.getQueryType() != null ? request.getQueryType() : QueryType.BATCH_UPDATE);
        job.setTargetWriteTable(request.getTargetWriteTable());
        job.setChunkSize(request.getChunkSize() != null ? request.getChunkSize() : 500);
        job.setExecutionMode(request.getExecutionMode() != null ? request.getExecutionMode() : ExecutionMode.REMOTE_HTTP);
        job.setBeanName(request.getBeanName());
        job.setMethodName(request.getMethodName());
        job.setTargetEndpoint(request.getTargetEndpoint());
        job.setHttpMethod(request.getHttpMethod() != null ? request.getHttpMethod() : "POST");
        job.setRetryLimit(request.getRetryLimit() != null ? request.getRetryLimit() : 3);
        job.setTimeoutSeconds(request.getTimeoutSeconds() != null ? request.getTimeoutSeconds() : 300);
        job.setStatus(request.getStatus() != null && !request.getStatus().isBlank()
                ? request.getStatus().trim().toUpperCase()
                : "ACTIVE");
        job.setDescription(request.getDescription());

        if (request.getDefaultParameters() != null) {
            job.getParameters().clear();
            for (Map.Entry<String, Object> entry : request.getDefaultParameters().entrySet()) {
                job.addParameter(JobParameter.builder()
                        .paramKey(entry.getKey())
                        .paramValue(entry.getValue() != null ? String.valueOf(entry.getValue()) : null)
                        .paramType("STRING")
                        .build());
            }
        }

        job = jobRepo.save(job);
        return mapToResponse(job);
    }

    @Transactional(readOnly = true)
    public Page<JobDefinitionResponse> listJobs(String search, JobType jobType, String status, Pageable pageable) {
        String cleanSearch = (search != null && !search.trim().isEmpty()) ? search.trim() : null;
        String cleanStatus = (status != null && !status.trim().isEmpty()) ? status.trim().toUpperCase() : null;
        Page<JobDefinition> page = jobRepo.searchJobs(cleanSearch, jobType, cleanStatus, pageable);
        return page.map(this::mapToResponse);
    }

    @Transactional(readOnly = true)
    public JobDefinitionResponse getJob(Long id) {
        JobDefinition job = jobRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("JobDefinition not found with ID: " + id));
        return mapToResponse(job);
    }

    @Transactional
    public void deleteJob(Long id) {
        JobDefinition job = jobRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("JobDefinition not found with ID: " + id));
        if (job.getSchedule() != null) {
            schedulerService.cancelSchedule(job.getSchedule().getId());
        }
        jobRepo.delete(job);
        log.info("Deleted JobDefinition [{}]", job.getJobCode());
    }

    public JobDefinitionResponse mapToResponse(JobDefinition job) {
        Map<String, String> params = new HashMap<>();
        if (job.getParameters() != null) {
            for (JobParameter p : job.getParameters()) {
                params.put(p.getParamKey(), p.getParamValue());
            }
        }

        JobScheduleResponse scheduleResp = null;
        if (job.getSchedule() != null) {
            JobSchedule s = job.getSchedule();
            scheduleResp = JobScheduleResponse.builder()
                    .id(s.getId())
                    .jobDefinitionId(job.getId())
                    .cronExpression(s.getCronExpression())
                    .timeZone(s.getTimeZone())
                    .isEnabled(s.getIsEnabled())
                    .startDate(s.getStartDate())
                    .endDate(s.getEndDate())
                    .lastRunAt(s.getLastRunAt())
                    .nextRunAt(s.getNextRunAt())
                    .build();
        }

        return JobDefinitionResponse.builder()
                .id(job.getId())
                .jobCode(job.getJobCode())
                .jobName(job.getJobName())
                .jobType(job.getJobType())
                .datasourceMode(job.getDatasourceMode())
                .targetSchema(job.getTargetSchema())
                .targetDataSourceId(job.getTargetDataSource() != null ? job.getTargetDataSource().getId() : null)
                .targetDataSourceCode(job.getTargetDataSource() != null ? job.getTargetDataSource().getDsCode() : null)
                .rawQuerySql(job.getRawQuerySql())
                .queryParametersInput(job.getQueryParametersInput())
                .processedQuerySql(job.getProcessedQuerySql())
                .isVerified(job.getIsVerified())
                .verificationDetails(job.getVerificationDetails())
                .queryType(job.getQueryType())
                .targetWriteTable(job.getTargetWriteTable())
                .chunkSize(job.getChunkSize())
                .executionMode(job.getExecutionMode())
                .beanName(job.getBeanName())
                .methodName(job.getMethodName())
                .targetEndpoint(job.getTargetEndpoint())
                .httpMethod(job.getHttpMethod())
                .retryLimit(job.getRetryLimit())
                .timeoutSeconds(job.getTimeoutSeconds())
                .status(job.getStatus())
                .description(job.getDescription())
                .defaultParameters(params)
                .schedule(scheduleResp)
                .createdAt(job.getCreatedAt())
                .updatedAt(job.getUpdatedAt())
                .build();
    }
}
