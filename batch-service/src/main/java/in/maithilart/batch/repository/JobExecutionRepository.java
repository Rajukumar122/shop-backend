package in.maithilart.batch.repository;

import in.maithilart.batch.constant.ExecutionStatus;
import in.maithilart.batch.entity.JobExecutionRecord;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface JobExecutionRepository extends JpaRepository<JobExecutionRecord, Long> {

    Optional<JobExecutionRecord> findByExecutionId(String executionId);

    Page<JobExecutionRecord> findByJobDefinitionIdOrderByCreatedAtDesc(Long jobDefinitionId, Pageable pageable);

    Page<JobExecutionRecord> findByStatusOrderByCreatedAtDesc(ExecutionStatus status, Pageable pageable);

    Page<JobExecutionRecord> findAllByOrderByCreatedAtDesc(Pageable pageable);
}
