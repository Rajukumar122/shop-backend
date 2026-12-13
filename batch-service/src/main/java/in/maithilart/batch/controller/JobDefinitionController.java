package in.maithilart.batch.controller;

import in.maithilart.batch.constant.JobType;
import in.maithilart.batch.dto.request.JobDefinitionRequest;
import in.maithilart.batch.dto.request.QueryVerificationRequest;
import in.maithilart.batch.dto.response.ApiResponse;
import in.maithilart.batch.dto.response.JobDefinitionResponse;
import in.maithilart.batch.dto.response.QueryVerificationResponse;
import in.maithilart.batch.service.JobDefinitionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/jobs")
@Tag(name = "Job Definition Management", description = "APIs for creating, updating, searching, and managing Batch Jobs (QUERY_JOB & BEAN_JOB)")
public class JobDefinitionController {

    private final JobDefinitionService jobService;

    public JobDefinitionController(JobDefinitionService jobService) {
        this.jobService = jobService;
    }

    @PostMapping("/query/verify")
    @Operation(summary = "Preview, compile, and dry-run verify a query with ?1, ?2 placeholders against target DB/schema without saving")
    public ResponseEntity<ApiResponse<QueryVerificationResponse>> verifyQuery(@Valid @RequestBody QueryVerificationRequest request) {
        QueryVerificationResponse response = jobService.verifyQuery(request);
        return ResponseEntity.ok(ApiResponse.ok(response, response.getMessage()));
    }

    @PostMapping
    @Operation(summary = "Create a new batch job (QUERY_JOB or BEAN_JOB) with automatic query compilation and verification")
    public ResponseEntity<ApiResponse<JobDefinitionResponse>> createJob(@Valid @RequestBody JobDefinitionRequest request) {
        JobDefinitionResponse response = jobService.createJob(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(response, "Job created successfully"));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update an existing batch job")
    public ResponseEntity<ApiResponse<JobDefinitionResponse>> updateJob(@PathVariable Long id,
                                                                        @Valid @RequestBody JobDefinitionRequest request) {
        JobDefinitionResponse response = jobService.updateJob(id, request);
        return ResponseEntity.ok(ApiResponse.ok(response, "Job updated successfully"));
    }

    @GetMapping
    @Operation(summary = "List batch jobs with optional filters, search, and pagination")
    public ResponseEntity<ApiResponse<Page<JobDefinitionResponse>>> listJobs(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) JobType jobType,
            @RequestParam(required = false) String status,
            @ParameterObject @PageableDefault(size = 20) Pageable pageable) {
        Page<JobDefinitionResponse> page = jobService.listJobs(search, jobType, status, pageable);
        return ResponseEntity.ok(ApiResponse.ok(page));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get full details of a specific batch job")
    public ResponseEntity<ApiResponse<JobDefinitionResponse>> getJob(@PathVariable Long id) {
        JobDefinitionResponse response = jobService.getJob(id);
        return ResponseEntity.ok(ApiResponse.ok(response));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a batch job and its schedule")
    public ResponseEntity<ApiResponse<Void>> deleteJob(@PathVariable Long id) {
        jobService.deleteJob(id);
        return ResponseEntity.ok(ApiResponse.ok(null, "Job deleted successfully"));
    }
}
