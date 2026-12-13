package in.maithilart.batch.controller;

import in.maithilart.batch.constant.TriggerType;
import in.maithilart.batch.dto.request.JobTriggerRequest;
import in.maithilart.batch.dto.response.ApiResponse;
import in.maithilart.batch.dto.response.JobExecutionResponse;
import in.maithilart.batch.entity.JobExecutionRecord;
import in.maithilart.batch.service.JobExecutionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/executions")
@Tag(name = "Job Execution & Monitoring", description = "APIs for triggering runs, tracking real-time status, step metrics, and viewing history")
public class JobExecutionController {

    private final JobExecutionService executionService;

    public JobExecutionController(JobExecutionService executionService) {
        this.executionService = executionService;
    }

    @PostMapping("/trigger/{jobId}")
    @Operation(summary = "Run a batch job immediately with optional parameter overrides")
    public ResponseEntity<ApiResponse<JobExecutionResponse>> triggerJob(
            @PathVariable Long jobId,
            @RequestBody(required = false) JobTriggerRequest request) {

        String triggeredBy = (request != null && request.getTriggeredBy() != null) ? request.getTriggeredBy() : "FRONTEND_ADMIN";
        var params = (request != null) ? request.getParameters() : null;

        JobExecutionRecord record = executionService.executeJob(jobId, params, TriggerType.MANUAL, triggeredBy);
        return ResponseEntity.ok(ApiResponse.ok(executionService.mapToResponse(record), "Job execution completed"));
    }

    @PostMapping("/trigger/{jobId}/async")
    @Operation(summary = "Queue a batch job asynchronously without blocking the HTTP request thread")
    public ResponseEntity<ApiResponse<java.util.Map<String, Object>>> triggerJobAsync(
            @PathVariable Long jobId,
            @RequestBody(required = false) JobTriggerRequest request) {

        String triggeredBy = (request != null && request.getTriggeredBy() != null) ? request.getTriggeredBy() : "FRONTEND_ADMIN";
        var params = (request != null) ? request.getParameters() : null;

        executionService.executeJobAsync(jobId, params, TriggerType.MANUAL, triggeredBy);
        return ResponseEntity.accepted().body(ApiResponse.ok(
                java.util.Map.of("jobId", jobId, "status", "QUEUED", "triggeredBy", triggeredBy),
                "Job execution queued asynchronously"
        ));
    }

    @GetMapping
    @Operation(summary = "Get execution history across all jobs or for a specific job")
    public ResponseEntity<ApiResponse<Page<JobExecutionResponse>>> getExecutionHistory(
            @RequestParam(required = false) Long jobId,
            @ParameterObject @PageableDefault(size = 20) Pageable pageable) {
        Page<JobExecutionResponse> history = executionService.getExecutionHistory(jobId, pageable);
        return ResponseEntity.ok(ApiResponse.ok(history));
    }

    @GetMapping("/{executionId}")
    @Operation(summary = "Get detailed execution breakdown and step counts for a specific run")
    public ResponseEntity<ApiResponse<JobExecutionResponse>> getExecutionDetail(@PathVariable String executionId) {
        JobExecutionResponse detail = executionService.getExecutionDetail(executionId);
        return ResponseEntity.ok(ApiResponse.ok(detail));
    }
}
