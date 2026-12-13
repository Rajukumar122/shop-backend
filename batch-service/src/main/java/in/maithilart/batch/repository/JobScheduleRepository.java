package in.maithilart.batch.repository;

import in.maithilart.batch.entity.JobSchedule;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface JobScheduleRepository extends JpaRepository<JobSchedule, Long> {

    Optional<JobSchedule> findByJobDefinitionId(Long jobDefinitionId);

    @Query("SELECT s FROM JobSchedule s JOIN FETCH s.jobDefinition j WHERE s.isEnabled = true AND j.status = 'ACTIVE'")
    List<JobSchedule> findAllActiveSchedules();
}
