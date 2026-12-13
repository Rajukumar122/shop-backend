package in.maithilart.batch.dto.response;

public class QueryVerificationResponse {

    private boolean valid;
    private String rawQuerySql;
    private String processedQuerySql;
    private String message;
    private String executionPlan;
    private String targetSchema;
    private Long verificationDurationMs;

    public QueryVerificationResponse() {
    }

    public QueryVerificationResponse(boolean valid, String rawQuerySql, String processedQuerySql,
                                     String message, String executionPlan, String targetSchema,
                                     Long verificationDurationMs) {
        this.valid = valid;
        this.rawQuerySql = rawQuerySql;
        this.processedQuerySql = processedQuerySql;
        this.message = message;
        this.executionPlan = executionPlan;
        this.targetSchema = targetSchema;
        this.verificationDurationMs = verificationDurationMs;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private boolean valid;
        private String rawQuerySql;
        private String processedQuerySql;
        private String message;
        private String executionPlan;
        private String targetSchema;
        private Long verificationDurationMs;

        public Builder valid(boolean valid) {
            this.valid = valid;
            return this;
        }

        public Builder rawQuerySql(String rawQuerySql) {
            this.rawQuerySql = rawQuerySql;
            return this;
        }

        public Builder processedQuerySql(String processedQuerySql) {
            this.processedQuerySql = processedQuerySql;
            return this;
        }

        public Builder message(String message) {
            this.message = message;
            return this;
        }

        public Builder executionPlan(String executionPlan) {
            this.executionPlan = executionPlan;
            return this;
        }

        public Builder targetSchema(String targetSchema) {
            this.targetSchema = targetSchema;
            return this;
        }

        public Builder verificationDurationMs(Long verificationDurationMs) {
            this.verificationDurationMs = verificationDurationMs;
            return this;
        }

        public QueryVerificationResponse build() {
            return new QueryVerificationResponse(valid, rawQuerySql, processedQuerySql,
                    message, executionPlan, targetSchema, verificationDurationMs);
        }
    }

    public boolean isValid() {
        return valid;
    }

    public boolean getValid() {
        return valid;
    }

    public void setValid(boolean valid) {
        this.valid = valid;
    }

    public String getRawQuerySql() {
        return rawQuerySql;
    }

    public void setRawQuerySql(String rawQuerySql) {
        this.rawQuerySql = rawQuerySql;
    }

    public String getProcessedQuerySql() {
        return processedQuerySql;
    }

    public void setProcessedQuerySql(String processedQuerySql) {
        this.processedQuerySql = processedQuerySql;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getExecutionPlan() {
        return executionPlan;
    }

    public void setExecutionPlan(String executionPlan) {
        this.executionPlan = executionPlan;
    }

    public String getTargetSchema() {
        return targetSchema;
    }

    public void setTargetSchema(String targetSchema) {
        this.targetSchema = targetSchema;
    }

    public Long getVerificationDurationMs() {
        return verificationDurationMs;
    }

    public void setVerificationDurationMs(Long verificationDurationMs) {
        this.verificationDurationMs = verificationDurationMs;
    }
}
