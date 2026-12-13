package in.maithilart.batch.dto.request;

import jakarta.validation.constraints.NotBlank;

public class DataSourceRegistryRequest {

    @NotBlank(message = "dsCode is required")
    private String dsCode;

    @NotBlank(message = "dsName is required")
    private String dsName;

    @NotBlank(message = "jdbcUrl is required")
    private String jdbcUrl;

    @NotBlank(message = "username is required")
    private String username;

    @NotBlank(message = "password is required")
    private String password;

    private String driverClassName = "org.postgresql.Driver";
    private String defaultSchema;
    private Integer maxPoolSize = 10;
    private Integer minIdle = 2;
    private Integer connectionTimeoutMs = 20000;
    private String description;

    public DataSourceRegistryRequest() {
    }

    public DataSourceRegistryRequest(String dsCode, String dsName, String jdbcUrl, String username,
                                     String password, String driverClassName, String defaultSchema,
                                     Integer maxPoolSize, Integer minIdle, Integer connectionTimeoutMs,
                                     String description) {
        this.dsCode = dsCode;
        this.dsName = dsName;
        this.jdbcUrl = jdbcUrl;
        this.username = username;
        this.password = password;
        this.driverClassName = driverClassName != null ? driverClassName : "org.postgresql.Driver";
        this.defaultSchema = defaultSchema;
        this.maxPoolSize = maxPoolSize != null ? maxPoolSize : 10;
        this.minIdle = minIdle != null ? minIdle : 2;
        this.connectionTimeoutMs = connectionTimeoutMs != null ? connectionTimeoutMs : 20000;
        this.description = description;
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

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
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

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }
}
