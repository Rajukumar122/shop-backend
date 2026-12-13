package in.maithilart.batch;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import in.maithilart.batch.constant.TriggerType;
import in.maithilart.batch.controller.JobExecutionController;
import in.maithilart.batch.entity.JobDefinition;
import in.maithilart.batch.entity.JobExecutionRecord;
import in.maithilart.batch.entity.JobSchedule;
import in.maithilart.batch.executor.BeanJobExecutor;
import in.maithilart.batch.repository.JobScheduleRepository;
import in.maithilart.batch.repository.JobStepExecutionRepository;
import in.maithilart.batch.service.DynamicSchedulerService;
import in.maithilart.batch.service.JobExecutionService;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationContext;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.client.RestTemplate;

@ExtendWith(MockitoExtension.class)
class BatchAsyncExecutionTests {

    @Mock private JobExecutionService executionService;
    @Mock private JobScheduleRepository scheduleRepo;
    @Mock private JobStepExecutionRepository stepRepo;
    @Mock private ApplicationContext applicationContext;

    @Test
    void triggerJobAsync_returnsAcceptedAndQueuesExecution() throws Exception {
        when(executionService.executeJobAsync(eq(10L), isNull(), eq(TriggerType.MANUAL), eq("FRONTEND_ADMIN")))
                .thenReturn(CompletableFuture.completedFuture(JobExecutionRecord.builder().executionId("EXEC-1").build()));

        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(new JobExecutionController(executionService)).build();

        mockMvc.perform(post("/api/v1/executions/trigger/10/async"))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.jobId").value(10))
                .andExpect(jsonPath("$.data.status").value("QUEUED"));

        verify(executionService, times(1))
                .executeJobAsync(eq(10L), isNull(), eq(TriggerType.MANUAL), eq("FRONTEND_ADMIN"));
        verify(executionService, never()).executeJob(any(), any(), any(), any());
    }

    @Test
    void dynamicSchedulerService_offloadsCronTaskToAsyncExecutor() {
        JobDefinition job = JobDefinition.builder().id(42L).jobCode("NIGHTLY_SYNC").build();
        JobSchedule schedule = JobSchedule.builder()
                .id(7L)
                .jobDefinition(job)
                .cronExpression("0 */5 * * * *")
                .timeZone("UTC")
                .isEnabled(true)
                .build();

        when(scheduleRepo.findById(7L)).thenReturn(Optional.of(schedule));
        when(scheduleRepo.save(any(JobSchedule.class))).thenAnswer(inv -> inv.getArgument(0));
        when(executionService.executeJobAsync(eq(42L), isNull(), eq(TriggerType.SCHEDULED), eq("CRON_SCHEDULER")))
                .thenReturn(CompletableFuture.completedFuture(null));

        DynamicSchedulerService scheduler = new DynamicSchedulerService(scheduleRepo, executionService);
        try {
            scheduler.scheduleJob(schedule);
            assertEquals(1, ((java.util.Map<?, ?>) ReflectionTestUtils.getField(scheduler, "activeTasks")).size());

            scheduler.dispatchScheduledJob(7L, 42L, "NIGHTLY_SYNC");

            verify(scheduleRepo, times(1)).save(schedule);
            verify(executionService, times(1))
                    .executeJobAsync(42L, null, TriggerType.SCHEDULED, "CRON_SCHEDULER");
            verify(executionService, never()).executeJob(any(), any(), any(), any());
        } finally {
            scheduler.shutdown();
        }
    }

    @Test
    void beanJobExecutor_configuresTimeoutRequestFactoryOnRestTemplate() {
        BeanJobExecutor executor = new BeanJobExecutor(applicationContext, stepRepo, new ObjectMapper(), 2500, 7500);
        RestTemplate rt = (RestTemplate) ReflectionTestUtils.getField(executor, "restTemplate");
        assertNotNull(rt);
        assertInstanceOf(SimpleClientHttpRequestFactory.class, rt.getRequestFactory());
    }
}
