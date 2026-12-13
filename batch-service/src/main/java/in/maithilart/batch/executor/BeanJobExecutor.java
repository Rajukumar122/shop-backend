package in.maithilart.batch.executor;

import com.fasterxml.jackson.databind.ObjectMapper;
import in.maithilart.batch.constant.ExecutionMode;
import in.maithilart.batch.constant.JobType;
import in.maithilart.batch.entity.JobDefinition;
import in.maithilart.batch.entity.JobExecutionRecord;
import in.maithilart.batch.entity.JobStepExecutionRecord;
import in.maithilart.batch.repository.JobStepExecutionRepository;
import in.maithilart.batch.util.ParameterInterpolator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationContext;
import org.springframework.http.*;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.lang.reflect.Method;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/**
 * Universal Bean Job Executor.
 * Supports:
 * 1. INTERNAL Mode: Reflection-based local Spring Bean invocation inside batch-service.
 * 2. REMOTE_HTTP Mode: High-performance, decoupled REST/Webhook invocation on other microservices.
 */
@Component
public class BeanJobExecutor implements JobExecutor {

    private static final Logger log = LoggerFactory.getLogger(BeanJobExecutor.class);

    private final ApplicationContext applicationContext;
    private final JobStepExecutionRepository stepRepo;
    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    public BeanJobExecutor(ApplicationContext applicationContext,
                           JobStepExecutionRepository stepRepo,
                           ObjectMapper objectMapper) {
        this(applicationContext, stepRepo, objectMapper, 10000, 60000);
    }

    @Autowired
    public BeanJobExecutor(ApplicationContext applicationContext,
                           JobStepExecutionRepository stepRepo,
                           ObjectMapper objectMapper,
                           @Value("${batch.remote.connect-timeout-ms:10000}") int connectTimeoutMs,
                           @Value("${batch.remote.read-timeout-ms:60000}") int readTimeoutMs) {
        this.applicationContext = applicationContext;
        this.stepRepo = stepRepo;
        this.objectMapper = objectMapper;
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(java.time.Duration.ofMillis(Math.max(1000, connectTimeoutMs)));
        factory.setReadTimeout(java.time.Duration.ofMillis(Math.max(1000, readTimeoutMs)));
        this.restTemplate = new RestTemplate(factory);
    }

    @Override
    public JobType getSupportedType() {
        return JobType.BEAN_JOB;
    }

    @Override
    public void execute(JobDefinition job, JobExecutionRecord execution, Map<String, Object> parameters) throws Exception {
        MDC.put("jobId", job.getJobCode());
        MDC.put("executionId", execution.getExecutionId());

        ExecutionMode mode = job.getExecutionMode() != null ? job.getExecutionMode() : ExecutionMode.REMOTE_HTTP;
        log.info("Starting BEAN_JOB [{}] in mode [{}]", job.getJobCode(), mode);

        JobStepExecutionRecord step = JobStepExecutionRecord.builder()
                .jobExecution(execution)
                .stepName("EXECUTE_BEAN_" + mode.name())
                .status("RUNNING")
                .startTime(LocalDateTime.now())
                .readCount(0L)
                .writeCount(0L)
                .filterCount(0L)
                .skipCount(0L)
                .build();
        step = stepRepo.save(step);

        try {
            if (mode == ExecutionMode.INTERNAL) {
                executeInternalBean(job, parameters, step);
            } else {
                executeRemoteHttp(job, execution, parameters, step);
            }

            step.setStatus("COMPLETED");
            step.setEndTime(LocalDateTime.now());
            stepRepo.save(step);

        } catch (Exception e) {
            log.error("BEAN_JOB execution failed: {}", e.getMessage(), e);
            step.setStatus("FAILED");
            step.setEndTime(LocalDateTime.now());
            step.setErrorDetails("Error: " + e.getMessage());
            stepRepo.save(step);
            throw e;
        } finally {
            MDC.remove("jobId");
            MDC.remove("executionId");
        }
    }

    private void executeInternalBean(JobDefinition job, Map<String, Object> parameters, JobStepExecutionRecord step) throws Exception {
        String beanName = job.getBeanName();
        String methodName = job.getMethodName();

        if (beanName == null || beanName.trim().isEmpty()) {
            throw new IllegalArgumentException("beanName must not be empty for INTERNAL BEAN_JOB");
        }

        log.info("Looking up internal Spring bean [{}] for method [{}]", beanName, methodName);
        Object targetBean = applicationContext.getBean(beanName);

        Method targetMethod = null;
        boolean takesMap = false;

        for (Method m : targetBean.getClass().getMethods()) {
            if (m.getName().equals(methodName)) {
                if (m.getParameterCount() == 1 && Map.class.isAssignableFrom(m.getParameterTypes()[0])) {
                    targetMethod = m;
                    takesMap = true;
                    break;
                } else if (m.getParameterCount() == 0) {
                    targetMethod = m;
                    takesMap = false;
                }
            }
        }

        if (targetMethod == null) {
            throw new NoSuchMethodException("Method '" + methodName + "' not found on bean '" + beanName + "'");
        }

        log.info("Invoking internal method [{}] on bean [{}]", targetMethod.getName(), beanName);
        Object result;
        if (takesMap) {
            result = targetMethod.invoke(targetBean, parameters);
        } else {
            result = targetMethod.invoke(targetBean);
        }

        step.setWriteCount(1L);
        log.info("Successfully executed internal bean. Result: {}", result);
    }

    private void executeRemoteHttp(JobDefinition job, JobExecutionRecord execution, Map<String, Object> parameters, JobStepExecutionRecord step) {
        String endpoint = job.getTargetEndpoint();
        if (endpoint == null || endpoint.trim().isEmpty()) {
            throw new IllegalArgumentException("targetEndpoint is required for REMOTE_HTTP BEAN_JOB");
        }

        // Interpolate URL variables if any
        String resolvedEndpoint = ParameterInterpolator.interpolate(endpoint, parameters);
        log.info("Invoking remote microservice endpoint: [{}] via HTTP [{}]", resolvedEndpoint, job.getHttpMethod());

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("X-Batch-Execution-Id", execution.getExecutionId());
        headers.set("X-Batch-Job-Code", job.getJobCode());

        Map<String, Object> payload = new HashMap<>();
        payload.put("jobCode", job.getJobCode());
        payload.put("executionId", execution.getExecutionId());
        payload.put("parameters", parameters);

        HttpEntity<Map<String, Object>> requestEntity = new HttpEntity<>(payload, headers);
        HttpMethod httpMethod = HttpMethod.valueOf(job.getHttpMethod() != null ? job.getHttpMethod().toUpperCase() : "POST");

        ResponseEntity<String> response = restTemplate.exchange(resolvedEndpoint, httpMethod, requestEntity, String.class);
        log.info("Remote microservice responded with status: [{}]", response.getStatusCode());

        if (response.getStatusCode().is2xxSuccessful()) {
            step.setWriteCount(1L);
            log.info("Remote microservice execution successful: {}", response.getBody());
        } else {
            throw new RuntimeException("Remote endpoint failed with HTTP " + response.getStatusCode() + ": " + response.getBody());
        }
    }
}
