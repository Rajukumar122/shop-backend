package in.maithilart.batch.dto.response;

import java.time.LocalDateTime;

public class DataSourceRegistryResponse {

    private Long id;
    private String dsCode;
    private String dsName;
    private String jdbcUrl;
    private String username;
    private String driverClassName;
    private String defaultSchema;
    private Integer maxPoolSize;
    private Integer minIdle;
    private String status;
    private String description;
    private LocalDateTime createdAt;

    public DataSourceRegistryResponse() {
    }

    public DataSourceRegistryResponse(Long id, String dsCode, String dsName, String jdbcUrl,
                                      String username, String driverClassName, String defaultSchema,
                                      Integer maxPoolSize, Integer minIdle, String status,
                                      String description, LocalDateTime createdAt) {
        this.id = id;
        this.dsCode = dsCode;
        this.dsName = dsName;
        this.jdbcUrl = jdbcUrl;
        this.username = username;
        this.driverClassName = driverClassName;
        this.defaultSchema = defaultSchema;
        this.maxPoolSize = maxPoolSize;
        this.minIdle = minIdle;
        this.status = status;
        this.description = description;
        this.createdAt = createdAt;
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
        private String driverClassName;
        private String defaultSchema;
        private Integer maxPoolSize;
        private Integer minIdle;
        private String status;
        private String description;
        private LocalDateTime createdAt;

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

        public DataSourceRegistryResponse build() {
            return new DataSourceRegistryResponse(id, dsCode, dsName, jdbcUrl, username,
                    driverClassName, defaultSchema, maxPoolSize, minIdle, status, description, createdAt);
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
}
