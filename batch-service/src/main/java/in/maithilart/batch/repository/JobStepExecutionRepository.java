package in.maithilart.batch.repository;

import in.maithilart.batch.entity.JobStepExecutionRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface JobStepExecutionRepository extends JpaRepository<JobStepExecutionRecord, Long> {

    List<JobStepExecutionRecord> findByJobExecutionId(Long jobExecutionId);
}
