package in.maithilart.batch.service;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import in.maithilart.batch.constant.DataSourceMode;
import in.maithilart.batch.entity.DataSourceRegistry;
import in.maithilart.batch.entity.JobDefinition;
import in.maithilart.batch.util.EncryptionUtil;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.Statement;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Universal Multi-DB and Multi-Schema Manager.
 * Seamlessly manages:
 * 1. PRIMARY_DB: The default batch datasource.
 * 2. SAME_DB_DIFFERENT_SCHEMA: Primary DB connection with dynamic schema context switching (SET search_path TO ...).
 * 3. EXTERNAL_DB: Dynamically pooled Hikari DataSources for external microservice databases (PostgreSQL, MySQL, etc.).
 */
@Service
public class DynamicDataSourceManager {

    private static final Logger log = LoggerFactory.getLogger(DynamicDataSourceManager.class);

    private final DataSource primaryDataSource;
    private final EncryptionUtil encryptionUtil;

    // Cache of external datasources keyed by dsCode
    private final Map<String, HikariDataSource> externalDataSources = new ConcurrentHashMap<>();

    public DynamicDataSourceManager(DataSource primaryDataSource, EncryptionUtil encryptionUtil) {
        this.primaryDataSource = primaryDataSource;
        this.encryptionUtil = encryptionUtil;
        log.info("Initialized DynamicDataSourceManager with Primary DataSource.");
    }

    /**
     * Obtains a dedicated SQL Connection tailored for the specific Job's DB & Schema requirements.
     */
    public Connection getConnectionForJob(JobDefinition job) throws Exception {
        DataSourceMode mode = job.getDatasourceMode();
        if (mode == null) {
            mode = DataSourceMode.PRIMARY_DB;
        }

        Connection connection;

        if (mode == DataSourceMode.EXTERNAL_DB) {
            DataSourceRegistry registry = job.getTargetDataSource();
            if (registry == null) {
                throw new IllegalStateException("Job " + job.getJobCode() + " specifies EXTERNAL_DB but no targetDataSource is linked!");
            }
            log.info("Obtaining connection for EXTERNAL_DB [dsCode: {}] with schema [{}]",
                    registry.getDsCode(), job.getTargetSchema() != null ? job.getTargetSchema() : registry.getDefaultSchema());
            connection = getOrCreateExternalDataSource(registry).getConnection();
            applySchemaIfPresent(connection, job.getTargetSchema() != null ? job.getTargetSchema() : registry.getDefaultSchema());
        } else if (mode == DataSourceMode.SAME_DB_DIFFERENT_SCHEMA) {
            String targetSchema = job.getTargetSchema();
            if (targetSchema == null || targetSchema.trim().isEmpty()) {
                throw new IllegalStateException("Job " + job.getJobCode() + " specifies SAME_DB_DIFFERENT_SCHEMA but targetSchema is empty!");
            }
            log.info("Obtaining connection from PRIMARY_DB and switching schema to [{}]", targetSchema);
            connection = primaryDataSource.getConnection();
            applySchemaIfPresent(connection, targetSchema);
        } else if (mode == DataSourceMode.PRIMARY_DB) {
            log.info("Obtaining connection from PRIMARY_DB using default schema.");
            connection = primaryDataSource.getConnection();
            if (job.getTargetSchema() != null && !job.getTargetSchema().trim().isEmpty()) {
                applySchemaIfPresent(connection, job.getTargetSchema());
            }
        } else {
            throw new UnsupportedOperationException("Unsupported DataSourceMode: " + mode);
        }

        return connection;
    }

    /**
     * Dynamically switches schema context for PostgreSQL or MySQL.
     */
    public void applySchemaIfPresent(Connection connection, String schemaName) {
        if (schemaName == null || schemaName.trim().isEmpty()) {
            return;
        }

        String safeSchema = schemaName.trim().replaceAll("[^a-zA-Z0-9_]", "");
        try (Statement stmt = connection.createStatement()) {
            String dbProductName = connection.getMetaData().getDatabaseProductName().toLowerCase();
            log.debug("Applying target schema [{}] for database product [{}]", safeSchema, dbProductName);

            if (dbProductName.contains("postgresql")) {
                stmt.execute("SET search_path TO " + safeSchema + ", public");
            } else if (dbProductName.contains("mysql")) {
                stmt.execute("USE " + safeSchema);
            } else {
                // Fallback attempt standard ANSI schema switch
                stmt.execute("SET SCHEMA '" + safeSchema + "'");
            }
            log.info("Successfully switched database schema context to [{}]", safeSchema);
        } catch (Exception e) {
            log.warn("Could not set schema context to [{}]: {}. Continuing with default schema.", safeSchema, e.getMessage());
        }
    }

    /**
     * Gets or creates a pooled HikariDataSource for the given external registry definition.
     */
    public synchronized HikariDataSource getOrCreateExternalDataSource(DataSourceRegistry registry) {
        return externalDataSources.computeIfAbsent(registry.getDsCode(), dsCode -> {
            log.info("Creating new HikariDataSource connection pool for external DB [dsCode: {}, url: {}]",
                    dsCode, registry.getJdbcUrl());

            HikariConfig config = new HikariConfig();
            config.setPoolName("HikariPool-External-" + dsCode);
            config.setJdbcUrl(registry.getJdbcUrl());
            config.setUsername(registry.getUsername());
            config.setPassword(encryptionUtil.decrypt(registry.getPasswordEncrypted()));
            config.setDriverClassName(registry.getDriverClassName());
            config.setMaximumPoolSize(registry.getMaxPoolSize() != null ? registry.getMaxPoolSize() : 10);
            config.setMinimumIdle(registry.getMinIdle() != null ? registry.getMinIdle() : 2);
            config.setConnectionTimeout(registry.getConnectionTimeoutMs() != null ? registry.getConnectionTimeoutMs() : 20000);
            config.setIdleTimeout(300000);
            config.setMaxLifetime(1800000);

            if (registry.getDefaultSchema() != null && !registry.getDefaultSchema().isEmpty()) {
                config.setSchema(registry.getDefaultSchema());
            }

            return new HikariDataSource(config);
        });
    }

    /**
     * Tests connectivity to a given DataSourceRegistry configuration.
     */
    public boolean testConnectivity(DataSourceRegistry registry) {
        log.info("Testing connectivity for external DB [code: {}, url: {}]", registry.getDsCode(), registry.getJdbcUrl());
        HikariConfig config = new HikariConfig();
        config.setJdbcUrl(registry.getJdbcUrl());
        config.setUsername(registry.getUsername());
        config.setPassword(encryptionUtil.decrypt(registry.getPasswordEncrypted()));
        config.setDriverClassName(registry.getDriverClassName());
        config.setMaximumPoolSize(2);
        config.setConnectionTimeout(5000);

        try (HikariDataSource testDs = new HikariDataSource(config);
             Connection conn = testDs.getConnection()) {
            boolean valid = conn.isValid(3);
            log.info("Connectivity test for [dsCode: {}] result: {}", registry.getDsCode(), valid);
            return valid;
        } catch (Exception e) {
            log.error("Connectivity test failed for [dsCode: {}]: {}", registry.getDsCode(), e.getMessage());
            return false;
        }
    }

    /**
     * Closes and evicts a cached DataSource (e.g., when modified or deleted).
     */
    public synchronized void evictDataSource(String dsCode) {
        HikariDataSource ds = externalDataSources.remove(dsCode);
        if (ds != null && !ds.isClosed()) {
            log.info("Closing and evicting HikariDataSource connection pool for [dsCode: {}]", dsCode);
            ds.close();
        }
    }

    @PreDestroy
    public void cleanup() {
        log.info("Shutting down all external Hikari connection pools...");
        externalDataSources.forEach((code, ds) -> {
            if (ds != null && !ds.isClosed()) {
                ds.close();
            }
        });
        externalDataSources.clear();
    }
}
