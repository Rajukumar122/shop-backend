package in.maithilart.batch.service;

import in.maithilart.batch.dto.request.DataSourceRegistryRequest;
import in.maithilart.batch.dto.response.DataSourceRegistryResponse;
import in.maithilart.batch.entity.DataSourceRegistry;
import in.maithilart.batch.exception.BatchServiceException;
import in.maithilart.batch.exception.ResourceNotFoundException;
import in.maithilart.batch.repository.DataSourceRegistryRepository;
import in.maithilart.batch.util.EncryptionUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class DataSourceRegistryService {

    private static final Logger log = LoggerFactory.getLogger(DataSourceRegistryService.class);

    private final DataSourceRegistryRepository dsRepo;
    private final DynamicDataSourceManager dsManager;
    private final EncryptionUtil encryptionUtil;

    public DataSourceRegistryService(DataSourceRegistryRepository dsRepo,
                                     DynamicDataSourceManager dsManager,
                                     EncryptionUtil encryptionUtil) {
        this.dsRepo = dsRepo;
        this.dsManager = dsManager;
        this.encryptionUtil = encryptionUtil;
    }

    @Transactional
    public DataSourceRegistryResponse registerDataSource(DataSourceRegistryRequest request) {
        log.info("Registering new external DataSource [code: {}, url: {}]", request.getDsCode(), request.getJdbcUrl());

        if (dsRepo.existsByDsCode(request.getDsCode())) {
            throw new BatchServiceException("DataSource with code '" + request.getDsCode() + "' already exists!");
        }

        DataSourceRegistry entity = DataSourceRegistry.builder()
                .dsCode(request.getDsCode().trim())
                .dsName(request.getDsName().trim())
                .jdbcUrl(request.getJdbcUrl().trim())
                .username(request.getUsername().trim())
                .passwordEncrypted(encryptionUtil.encrypt(request.getPassword()))
                .driverClassName(request.getDriverClassName() != null ? request.getDriverClassName() : "org.postgresql.Driver")
                .defaultSchema(request.getDefaultSchema())
                .maxPoolSize(request.getMaxPoolSize() != null ? request.getMaxPoolSize() : 10)
                .minIdle(request.getMinIdle() != null ? request.getMinIdle() : 2)
                .connectionTimeoutMs(request.getConnectionTimeoutMs() != null ? request.getConnectionTimeoutMs() : 20000)
                .description(request.getDescription())
                .status("ACTIVE")
                .build();

        // Optional connectivity pre-check
        boolean reachable = dsManager.testConnectivity(entity);
        if (!reachable) {
            log.warn("Warning: Initial connectivity test failed for DataSource [{}]. Saving anyway.", request.getDsCode());
        }

        entity = dsRepo.save(entity);
        return mapToResponse(entity);
    }

    public List<DataSourceRegistryResponse> listDataSources() {
        return dsRepo.findAll().stream().map(this::mapToResponse).toList();
    }

    public DataSourceRegistryResponse getDataSource(Long id) {
        return dsRepo.findById(id).map(this::mapToResponse)
                .orElseThrow(() -> new ResourceNotFoundException("DataSource not found with ID: " + id));
    }

    public boolean testConnection(Long id) {
        DataSourceRegistry registry = dsRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("DataSource not found with ID: " + id));
        return dsManager.testConnectivity(registry);
    }

    @Transactional
    public void deleteDataSource(Long id) {
        DataSourceRegistry registry = dsRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("DataSource not found with ID: " + id));
        dsManager.evictDataSource(registry.getDsCode());
        dsRepo.delete(registry);
        log.info("Deleted and evicted external DataSource [{}]", registry.getDsCode());
    }

    public DataSourceRegistryResponse mapToResponse(DataSourceRegistry r) {
        return DataSourceRegistryResponse.builder()
                .id(r.getId())
                .dsCode(r.getDsCode())
                .dsName(r.getDsName())
                .jdbcUrl(r.getJdbcUrl())
                .username(r.getUsername())
                .driverClassName(r.getDriverClassName())
                .defaultSchema(r.getDefaultSchema())
                .maxPoolSize(r.getMaxPoolSize())
                .minIdle(r.getMinIdle())
                .status(r.getStatus())
                .description(r.getDescription())
                .createdAt(r.getCreatedAt())
                .build();
    }
}
