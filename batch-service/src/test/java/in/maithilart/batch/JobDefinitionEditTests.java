package in.maithilart.batch;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import in.maithilart.batch.constant.DataSourceMode;
import in.maithilart.batch.constant.ExecutionMode;
import in.maithilart.batch.constant.JobType;
import in.maithilart.batch.constant.QueryType;
import in.maithilart.batch.controller.JobDefinitionController;
import in.maithilart.batch.dto.request.JobDefinitionRequest;
import in.maithilart.batch.dto.request.QueryVerificationRequest;
import in.maithilart.batch.dto.response.JobDefinitionResponse;
import in.maithilart.batch.dto.response.QueryVerificationResponse;
import in.maithilart.batch.engine.QueryCreatorEngine;
import in.maithilart.batch.entity.JobDefinition;
import in.maithilart.batch.entity.JobParameter;
import in.maithilart.batch.exception.BatchServiceException;
import in.maithilart.batch.exception.GlobalExceptionHandler;
import in.maithilart.batch.exception.ResourceNotFoundException;
import in.maithilart.batch.repository.DataSourceRegistryRepository;
import in.maithilart.batch.repository.JobDefinitionRepository;
import in.maithilart.batch.repository.JobScheduleRepository;
import in.maithilart.batch.service.DynamicDataSourceManager;
import in.maithilart.batch.service.DynamicSchedulerService;
import in.maithilart.batch.service.JobDefinitionService;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

@ExtendWith(MockitoExtension.class)
class JobDefinitionEditTests {

    @Mock private JobDefinitionRepository jobRepo;
    @Mock private JobScheduleRepository scheduleRepo;
    @Mock private DataSourceRegistryRepository dsRepo;
    @Mock private DynamicSchedulerService schedulerService;
    @Mock private DynamicDataSourceManager dataSourceManager;

    private QueryCreatorEngine queryEngine;
    private JobDefinitionService jobService;
    private MockMvc mockMvc;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        queryEngine = spy(new QueryCreatorEngine(dataSourceManager, dsRepo, objectMapper));
        jobService = new JobDefinitionService(jobRepo, scheduleRepo, dsRepo, schedulerService, queryEngine);
        mockMvc = MockMvcBuilders.standaloneSetup(new JobDefinitionController(jobService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void updateQueryJob_recompilesSqlUpdatesControlsAndReturnsUpdatedJob() throws Exception {
        JobDefinition existing = JobDefinition.builder()
                .id(10L)
                .jobCode("OLD_QUERY_JOB")
                .jobName("Old Query Job")
                .jobType(JobType.QUERY_JOB)
                .datasourceMode(DataSourceMode.SAME_DB_DIFFERENT_SCHEMA)
                .targetSchema("order_schema")
                .rawQuerySql("UPDATE orders SET status = ?1")
                .status("ACTIVE")
                .build();

        when(jobRepo.findById(10L)).thenReturn(Optional.of(existing));
        when(jobRepo.existsByJobCode("CANCEL_STALE_ORDERS")).thenReturn(false);
        when(jobRepo.save(any(JobDefinition.class))).thenAnswer(inv -> inv.getArgument(0));
        doReturn(QueryVerificationResponse.builder()
                .valid(true)
                .message("Verified OK")
                .executionPlan("Seq Scan on orders")
                .build())
                .when(queryEngine).verifyQuery(any(QueryVerificationRequest.class));

        JobDefinitionRequest req = new JobDefinitionRequest();
        req.setJobCode("CANCEL_STALE_ORDERS");
        req.setJobName("  Updated Cancel Orders  ");
        req.setJobType(JobType.QUERY_JOB);
        req.setDatasourceMode(DataSourceMode.SAME_DB_DIFFERENT_SCHEMA);
        req.setTargetSchema("bms");
        req.setRawQuerySql("UPDATE t_order SET status = ?1 WHERE amount > ?2");
        req.setPositionalParameters(List.of("CANCELLED", "500"));
        req.setQueryType(QueryType.SELECT_EXPORT);
        req.setChunkSize(250);
        req.setTimeoutSeconds(120);
        req.setRetryLimit(1);
        req.setStatus("inactive");
        req.setDescription("Edited query job");
        req.setVerifyBeforeSave(true);

        mockMvc.perform(put("/api/v1/jobs/10")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.jobCode").value("CANCEL_STALE_ORDERS"))
                .andExpect(jsonPath("$.data.jobName").value("Updated Cancel Orders"))
                .andExpect(jsonPath("$.data.targetSchema").value("bms"))
                .andExpect(jsonPath("$.data.processedQuerySql").value("UPDATE t_order SET status = 'CANCELLED' WHERE amount > 500"))
                .andExpect(jsonPath("$.data.isVerified").value(true))
                .andExpect(jsonPath("$.data.queryType").value("SELECT_EXPORT"))
                .andExpect(jsonPath("$.data.chunkSize").value(250))
                .andExpect(jsonPath("$.data.timeoutSeconds").value(120))
                .andExpect(jsonPath("$.data.retryLimit").value(1))
                .andExpect(jsonPath("$.data.status").value("INACTIVE"))
                .andExpect(jsonPath("$.data.description").value("Edited query job"));
    }

    @Test
    void updateBeanJob_replacesDefaultParametersAndEndpoint() throws Exception {
        JobDefinition existing = JobDefinition.builder()
                .id(20L)
                .jobCode("SYNC_STOCK")
                .jobName("Sync Stock")
                .jobType(JobType.BEAN_JOB)
                .executionMode(ExecutionMode.REMOTE_HTTP)
                .targetEndpoint("http://localhost:8002/old")
                .httpMethod("POST")
                .status("ACTIVE")
                .build();
        existing.addParameter(JobParameter.builder().paramKey("oldKey").paramValue("oldVal").build());

        when(jobRepo.findById(20L)).thenReturn(Optional.of(existing));
        when(jobRepo.save(any(JobDefinition.class))).thenAnswer(inv -> inv.getArgument(0));

        JobDefinitionRequest req = new JobDefinitionRequest();
        req.setJobCode("SYNC_STOCK");
        req.setJobName("Sync Stock V2");
        req.setJobType(JobType.BEAN_JOB);
        req.setExecutionMode(ExecutionMode.REMOTE_HTTP);
        req.setHttpMethod("PUT");
        req.setTargetEndpoint("http://localhost:8002/product/stock/sync");
        req.setDefaultParameters(Map.of("warehouseId", "WH-02", "dryRun", false));
        req.setTimeoutSeconds(90);
        req.setRetryLimit(2);
        req.setStatus("ACTIVE");
        req.setDescription("Updated webhook job");

        JobDefinitionResponse resp = jobService.updateJob(20L, req);
        assertEquals("Sync Stock V2", resp.getJobName());
        assertEquals("PUT", resp.getHttpMethod());
        assertEquals("http://localhost:8002/product/stock/sync", resp.getTargetEndpoint());
        assertEquals(2, resp.getDefaultParameters().size());
        assertNull(resp.getDefaultParameters().get("oldKey"));
        assertEquals("WH-02", resp.getDefaultParameters().get("warehouseId"));
        assertEquals("false", resp.getDefaultParameters().get("dryRun"));
    }

    @Test
    void updateJob_rejectsDuplicateJobCodeAndMissingJob() throws Exception {
        JobDefinition existing = JobDefinition.builder()
                .id(30L)
                .jobCode("JOB_A")
                .jobName("Job A")
                .jobType(JobType.BEAN_JOB)
                .build();

        when(jobRepo.findById(30L)).thenReturn(Optional.of(existing));
        when(jobRepo.existsByJobCode("JOB_B")).thenReturn(true);
        when(jobRepo.findById(999L)).thenReturn(Optional.empty());

        JobDefinitionRequest dupReq = new JobDefinitionRequest();
        dupReq.setJobCode("JOB_B");
        dupReq.setJobName("Job B");
        dupReq.setJobType(JobType.BEAN_JOB);

        assertThrows(BatchServiceException.class, () -> jobService.updateJob(30L, dupReq));
        assertThrows(ResourceNotFoundException.class, () -> jobService.updateJob(999L, dupReq));

        mockMvc.perform(get("/api/v1/jobs/999"))
                .andExpect(status().isNotFound());
    }
}
