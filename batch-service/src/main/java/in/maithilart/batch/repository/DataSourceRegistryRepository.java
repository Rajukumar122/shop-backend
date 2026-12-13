package in.maithilart.batch.repository;

import in.maithilart.batch.entity.DataSourceRegistry;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface DataSourceRegistryRepository extends JpaRepository<DataSourceRegistry, Long> {

    Optional<DataSourceRegistry> findByDsCode(String dsCode);

    boolean existsByDsCode(String dsCode);
}
