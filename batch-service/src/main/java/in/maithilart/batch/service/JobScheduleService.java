package in.maithilart.batch.service;

import in.maithilart.batch.dto.request.JobScheduleRequest;
import in.maithilart.batch.dto.response.JobScheduleResponse;
import in.maithilart.batch.entity.JobDefinition;
import in.maithilart.batch.entity.JobSchedule;
import in.maithilart.batch.exception.ResourceNotFoundException;
import in.maithilart.batch.repository.JobDefinitionRepository;
import in.maithilart.batch.repository.JobScheduleRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class JobScheduleService {

    private static final Logger log = LoggerFactory.getLogger(JobScheduleService.class);

    private final JobScheduleRepository scheduleRepo;
    private final JobDefinitionRepository jobRepo;
    private final DynamicSchedulerService dynamicScheduler;

    public JobScheduleService(JobScheduleRepository scheduleRepo,
                              JobDefinitionRepository jobRepo,
                              DynamicSchedulerService dynamicScheduler) {
        this.scheduleRepo = scheduleRepo;
        this.jobRepo = jobRepo;
        this.dynamicScheduler = dynamicScheduler;
    }

    @Transactional
    public JobScheduleResponse updateOrCreateSchedule(Long jobDefId, JobScheduleRequest request) {
        JobDefinition job = jobRepo.findById(jobDefId)
                .orElseThrow(() -> new ResourceNotFoundException("JobDefinition not found: " + jobDefId));

        JobSchedule schedule = job.getSchedule();
        if (schedule == null) {
            schedule = JobSchedule.builder()
                    .jobDefinition(job)
                    .cronExpression(request.getCronExpression())
                    .timeZone(request.getTimeZone() != null ? request.getTimeZone() : "UTC")
                    .isEnabled(request.getIsEnabled() != null ? request.getIsEnabled() : true)
                    .startDate(request.getStartDate())
                    .endDate(request.getEndDate())
                    .build();
            job.setSchedule(schedule);
        } else {
            schedule.setCronExpression(request.getCronExpression());
            if (request.getTimeZone() != null) schedule.setTimeZone(request.getTimeZone());
            if (request.getIsEnabled() != null) schedule.setIsEnabled(request.getIsEnabled());
            schedule.setStartDate(request.getStartDate());
            schedule.setEndDate(request.getEndDate());
        }

        schedule = scheduleRepo.save(schedule);

        if (Boolean.TRUE.equals(schedule.getIsEnabled())) {
            dynamicScheduler.scheduleJob(schedule);
        } else {
            dynamicScheduler.cancelSchedule(schedule.getId());
        }

        return mapToResponse(schedule);
    }

    public void pauseSchedule(Long scheduleId) {
        dynamicScheduler.pauseSchedule(scheduleId);
    }

    public void resumeSchedule(Long scheduleId) {
        dynamicScheduler.resumeSchedule(scheduleId);
    }

    public JobScheduleResponse mapToResponse(JobSchedule s) {
        return JobScheduleResponse.builder()
                .id(s.getId())
                .jobDefinitionId(s.getJobDefinition().getId())
                .cronExpression(s.getCronExpression())
                .timeZone(s.getTimeZone())
                .isEnabled(s.getIsEnabled())
                .startDate(s.getStartDate())
                .endDate(s.getEndDate())
                .lastRunAt(s.getLastRunAt())
                .nextRunAt(s.getNextRunAt())
                .build();
    }
}
