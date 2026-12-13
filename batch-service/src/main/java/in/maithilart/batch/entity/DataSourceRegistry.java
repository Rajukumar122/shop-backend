package in.maithilart.batch.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "batch_datasource_registry", schema = "batch_schema")
public class DataSourceRegistry {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "ds_code", nullable = false, unique = true, length = 100)
    private String dsCode;

    @Column(name = "ds_name", nullable = false, length = 200)
    private String dsName;

    @Column(name = "jdbc_url", nullable = false, columnDefinition = "TEXT")
    private String jdbcUrl;

    @Column(name = "username", nullable = false, length = 100)
    private String username;

    @Column(name = "password_encrypted", nullable = false, columnDefinition = "TEXT")
    private String passwordEncrypted;

    @Column(name = "driver_class_name", length = 200)
    private String driverClassName = "org.postgresql.Driver";

    @Column(name = "default_schema", length = 100)
    private String defaultSchema;

    @Column(name = "max_pool_size")
    private Integer maxPoolSize = 10;

    @Column(name = "min_idle")
    private Integer minIdle = 2;

    @Column(name = "connection_timeout_ms")
    private Integer connectionTimeoutMs = 20000;

    @Column(name = "status", length = 20)
    private String status = "ACTIVE";

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    public DataSourceRegistry() {
    }

    public DataSourceRegistry(Long id, String dsCode, String dsName, String jdbcUrl, String username,
                              String passwordEncrypted, String driverClassName, String defaultSchema,
                              Integer maxPoolSize, Integer minIdle, Integer connectionTimeoutMs,
                              String status, String description, LocalDateTime createdAt, LocalDateTime updatedAt) {
        this.id = id;
        this.dsCode = dsCode;
        this.dsName = dsName;
        this.jdbcUrl = jdbcUrl;
        this.username = username;
        this.passwordEncrypted = passwordEncrypted;
        this.driverClassName = driverClassName != null ? driverClassName : "org.postgresql.Driver";
        this.defaultSchema = defaultSchema;
        this.maxPoolSize = maxPoolSize != null ? maxPoolSize : 10;
        this.minIdle = minIdle != null ? minIdle : 2;
        this.connectionTimeoutMs = connectionTimeoutMs != null ? connectionTimeoutMs : 20000;
        this.status = status != null ? status : "ACTIVE";
        this.description = description;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private Long id;
        private String dsCode;
        private String dsName;
        private String jdbcUrl;
        private String username;
        private String passwordEncrypted;
        private String driverClassName = "org.postgresql.Driver";
        private String defaultSchema;
        private Integer maxPoolSize = 10;
        private Integer minIdle = 2;
        private Integer connectionTimeoutMs = 20000;
        private String status = "ACTIVE";
        private String description;
        private LocalDateTime createdAt;
        private LocalDateTime updatedAt;

        public Builder id(Long id) {
            this.id = id;
            return this;
        }

        public Builder dsCode(String dsCode) {
            this.dsCode = dsCode;
            return this;
        }

        public Builder dsName(String dsName) {
            this.dsName = dsName;
            return this;
        }

        public Builder jdbcUrl(String jdbcUrl) {
            this.jdbcUrl = jdbcUrl;
            return this;
        }

        public Builder username(String username) {
            this.username = username;
            return this;
        }

        public Builder passwordEncrypted(String passwordEncrypted) {
            this.passwordEncrypted = passwordEncrypted;
            return this;
        }

        public Builder driverClassName(String driverClassName) {
            this.driverClassName = driverClassName;
            return this;
        }

        public Builder defaultSchema(String defaultSchema) {
            this.defaultSchema = defaultSchema;
            return this;
        }

        public Builder maxPoolSize(Integer maxPoolSize) {
            this.maxPoolSize = maxPoolSize;
            return this;
        }

        public Builder minIdle(Integer minIdle) {
            this.minIdle = minIdle;
            return this;
        }

        public Builder connectionTimeoutMs(Integer connectionTimeoutMs) {
            this.connectionTimeoutMs = connectionTimeoutMs;
            return this;
        }

        public Builder status(String status) {
            this.status = status;
            return this;
        }

        public Builder description(String description) {
            this.description = description;
            return this;
        }

        public Builder createdAt(LocalDateTime createdAt) {
            this.createdAt = createdAt;
            return this;
        }

        public Builder updatedAt(LocalDateTime updatedAt) {
            this.updatedAt = updatedAt;
            return this;
        }

        public DataSourceRegistry build() {
            return new DataSourceRegistry(id, dsCode, dsName, jdbcUrl, username,
                    passwordEncrypted, driverClassName, defaultSchema, maxPoolSize,
                    minIdle, connectionTimeoutMs, status, description, createdAt, updatedAt);
        }
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getDsCode() {
        return dsCode;
    }

    public void setDsCode(String dsCode) {
        this.dsCode = dsCode;
    }

    public String getDsName() {
        return dsName;
    }

    public void setDsName(String dsName) {
        this.dsName = dsName;
    }

    public String getJdbcUrl() {
        return jdbcUrl;
    }

    public void setJdbcUrl(String jdbcUrl) {
        this.jdbcUrl = jdbcUrl;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPasswordEncrypted() {
        return passwordEncrypted;
    }

    public void setPasswordEncrypted(String passwordEncrypted) {
        this.passwordEncrypted = passwordEncrypted;
    }

    public String getDriverClassName() {
        return driverClassName;
    }

    public void setDriverClassName(String driverClassName) {
        this.driverClassName = driverClassName;
    }

    public String getDefaultSchema() {
        return defaultSchema;
    }

    public void setDefaultSchema(String defaultSchema) {
        this.defaultSchema = defaultSchema;
    }

    public Integer getMaxPoolSize() {
        return maxPoolSize;
    }

    public void setMaxPoolSize(Integer maxPoolSize) {
        this.maxPoolSize = maxPoolSize;
    }

    public Integer getMinIdle() {
        return minIdle;
    }

    public void setMinIdle(Integer minIdle) {
        this.minIdle = minIdle;
    }

    public Integer getConnectionTimeoutMs() {
        return connectionTimeoutMs;
    }

    public void setConnectionTimeoutMs(Integer connectionTimeoutMs) {
        this.connectionTimeoutMs = connectionTimeoutMs;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
