package in.maithilart.batch.dto.request;

import in.maithilart.batch.constant.DataSourceMode;
import jakarta.validation.constraints.NotBlank;

import java.util.List;
import java.util.Map;

public class QueryVerificationRequest {

    @NotBlank(message = "rawQuerySql is required")
    private String rawQuerySql;

    // Positional parameters for ?1, ?2, ?3... can be passed as a List or Map<Integer, Object>
    private List<Object> positionalParameters;
    private Map<Integer, Object> indexedParameters;

    // Target DB and Schema to verify against
    private DataSourceMode datasourceMode = DataSourceMode.PRIMARY_DB;

    private String targetSchema; // e.g. "order_schema", "product_schema"
    private Long targetDataSourceId; // If EXTERNAL_DB

    public QueryVerificationRequest() {
    }

    public QueryVerificationRequest(String rawQuerySql, List<Object> positionalParameters,
                                    Map<Integer, Object> indexedParameters, DataSourceMode datasourceMode,
                                    String targetSchema, Long targetDataSourceId) {
        this.rawQuerySql = rawQuerySql;
        this.positionalParameters = positionalParameters;
        this.indexedParameters = indexedParameters;
        this.datasourceMode = datasourceMode != null ? datasourceMode : DataSourceMode.PRIMARY_DB;
        this.targetSchema = targetSchema;
        this.targetDataSourceId = targetDataSourceId;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private String rawQuerySql;
        private List<Object> positionalParameters;
        private Map<Integer, Object> indexedParameters;
        private DataSourceMode datasourceMode = DataSourceMode.PRIMARY_DB;
        private String targetSchema;
        private Long targetDataSourceId;

        public Builder rawQuerySql(String rawQuerySql) {
            this.rawQuerySql = rawQuerySql;
            return this;
        }

        public Builder positionalParameters(List<Object> positionalParameters) {
            this.positionalParameters = positionalParameters;
            return this;
        }

        public Builder indexedParameters(Map<Integer, Object> indexedParameters) {
            this.indexedParameters = indexedParameters;
            return this;
        }

        public Builder datasourceMode(DataSourceMode datasourceMode) {
            this.datasourceMode = datasourceMode;
            return this;
        }

        public Builder targetSchema(String targetSchema) {
            this.targetSchema = targetSchema;
            return this;
        }

        public Builder targetDataSourceId(Long targetDataSourceId) {
            this.targetDataSourceId = targetDataSourceId;
            return this;
        }

        public QueryVerificationRequest build() {
            return new QueryVerificationRequest(rawQuerySql, positionalParameters,
                    indexedParameters, datasourceMode, targetSchema, targetDataSourceId);
        }
    }

    public String getRawQuerySql() {
        return rawQuerySql;
    }

    public void setRawQuerySql(String rawQuerySql) {
        this.rawQuerySql = rawQuerySql;
    }

    public List<Object> getPositionalParameters() {
        return positionalParameters;
    }

    public void setPositionalParameters(List<Object> positionalParameters) {
        this.positionalParameters = positionalParameters;
    }

    public Map<Integer, Object> getIndexedParameters() {
        return indexedParameters;
    }

    public void setIndexedParameters(Map<Integer, Object> indexedParameters) {
        this.indexedParameters = indexedParameters;
    }

    public DataSourceMode getDatasourceMode() {
        return datasourceMode;
    }

    public void setDatasourceMode(DataSourceMode datasourceMode) {
        this.datasourceMode = datasourceMode;
    }

    public String getTargetSchema() {
        return targetSchema;
    }

    public void setTargetSchema(String targetSchema) {
        this.targetSchema = targetSchema;
    }

    public Long getTargetDataSourceId() {
        return targetDataSourceId;
    }

    public void setTargetDataSourceId(Long targetDataSourceId) {
        this.targetDataSourceId = targetDataSourceId;
    }
}
