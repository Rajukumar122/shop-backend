package in.maithilart.batch.repository;

import in.maithilart.batch.constant.JobType;
import in.maithilart.batch.entity.JobDefinition;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface JobDefinitionRepository extends JpaRepository<JobDefinition, Long> {

    Optional<JobDefinition> findByJobCode(String jobCode);

    boolean existsByJobCode(String jobCode);

    @Query("SELECT j FROM JobDefinition j WHERE " +
           "(:query IS NULL OR :query = '' OR LOWER(j.jobName) LIKE LOWER(CONCAT('%', :query, '%')) OR LOWER(j.jobCode) LIKE LOWER(CONCAT('%', :query, '%'))) AND " +
           "(:jobType IS NULL OR j.jobType = :jobType) AND " +
           "(:status IS NULL OR :status = '' OR j.status = :status)")
    Page<JobDefinition> searchJobs(@Param("query") String query,
                                   @Param("jobType") JobType jobType,
                                   @Param("status") String status,
                                   Pageable pageable);
}
