package in.maithilart.batch.engine;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import in.maithilart.batch.constant.DataSourceMode;
import in.maithilart.batch.dto.request.QueryVerificationRequest;
import in.maithilart.batch.dto.response.QueryVerificationResponse;
import in.maithilart.batch.entity.DataSourceRegistry;
import in.maithilart.batch.entity.JobDefinition;
import in.maithilart.batch.repository.DataSourceRegistryRepository;
import in.maithilart.batch.service.DynamicDataSourceManager;
import in.maithilart.batch.util.ParameterInterpolator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Intelligent Query Creator & Verification Engine.
 * 
 * Responsibilities:
 * 1. Takes raw query containing standard positional placeholders (?1, ?2, ?3...)
 * 2. Parses and binds inputs based on their 1-based index with SQL type safety.
 * 3. Resolves dynamic template variables (e.g., {{today}}, {{yesterday}}).
 * 4. Compiles the final processed query.
 * 5. Runs dry-run verification against the target DB and target schema (e.g. order_schema, product_schema)
 *    using non-mutating EXPLAIN or transaction rollback, ensuring syntax, table, and column correctness
 *    without modifying data!
 */
@Component
public class QueryCreatorEngine {

    private static final Logger log = LoggerFactory.getLogger(QueryCreatorEngine.class);
    // Supports ?1, ?2 (prefix), 1?, 2? (suffix), or unnumbered ? (sequential)
    private static final Pattern POSITIONAL_PARAM_PATTERN = 
            Pattern.compile("(?:\\?([1-9][0-9]*)|\\b([1-9][0-9]*)\\?|(\\?))");

    private final DynamicDataSourceManager dataSourceManager;
    private final DataSourceRegistryRepository dsRegistryRepo;
    private final ObjectMapper objectMapper;

    public QueryCreatorEngine(DynamicDataSourceManager dataSourceManager,
                              DataSourceRegistryRepository dsRegistryRepo,
                              ObjectMapper objectMapper) {
        this.dataSourceManager = dataSourceManager;
        this.dsRegistryRepo = dsRegistryRepo;
        this.objectMapper = objectMapper;
    }

    /**
     * Compiles raw SQL with ?1, ?2 placeholders into the final executable SQL.
     */
    public String compileQuery(String rawSql, List<Object> positionalValues, Map<Integer, Object> indexedValues) {
        if (rawSql == null || rawSql.trim().isEmpty()) {
            return rawSql;
        }

        // Merge list and indexed map into a 1-based map
        Map<Integer, Object> paramMap = new HashMap<>();
        if (positionalValues != null) {
            for (int i = 0; i < positionalValues.size(); i++) {
                paramMap.put(i + 1, positionalValues.get(i));
            }
        }
        if (indexedValues != null) {
            paramMap.putAll(indexedValues);
        }

        log.debug("Compiling raw query with parameters: {}", paramMap);

        // First interpolate date/time/runtime macros in parameters and query
        String interpolatedSql = ParameterInterpolator.interpolate(rawSql, null);

        Matcher matcher = POSITIONAL_PARAM_PATTERN.matcher(interpolatedSql);
        StringBuilder sb = new StringBuilder();
        int autoIndex = 1;

        while (matcher.find()) {
            int index;
            if (matcher.group(1) != null) {
                index = Integer.parseInt(matcher.group(1));
            } else if (matcher.group(2) != null) {
                index = Integer.parseInt(matcher.group(2));
            } else {
                index = autoIndex++;
            }

            Object value = paramMap.get(index);

            if (value == null && !paramMap.containsKey(index)) {
                log.warn("Placeholder [{}] (index {}) was found in query but no corresponding value was provided!",
                        matcher.group(), index);
                matcher.appendReplacement(sb, Matcher.quoteReplacement(matcher.group()));
            } else {
                String formattedValue = formatSqlValue(value);
                matcher.appendReplacement(sb, Matcher.quoteReplacement(formattedValue));
            }
        }
        matcher.appendTail(sb);

        String compiledSql = sb.toString();
        log.info("Query successfully compiled from [raw: {}] to [processed: {}]", rawSql, compiledSql);
        return compiledSql;
    }

    /**
     * Formats a raw value into a safe SQL literal.
     */
    private String formatSqlValue(Object value) {
        if (value == null) {
            return "NULL";
        }

        String strVal = String.valueOf(value).trim();

        // Handle dynamic template tokens inside parameters
        strVal = ParameterInterpolator.interpolate(strVal, null);

        if (value instanceof Number || strVal.matches("^-?\\d+(\\.\\d+)?$")) {
            return strVal;
        }

        if (value instanceof Boolean || "true".equalsIgnoreCase(strVal) || "false".equalsIgnoreCase(strVal)) {
            return strVal.toLowerCase();
        }

        // If it's already properly quoted, keep it
        if (strVal.startsWith("'") && strVal.endsWith("'")) {
            return strVal;
        }

        // Escape single quotes for SQL safety
        String escaped = strVal.replace("'", "''");
        return "'" + escaped + "'";
    }

    /**
     * Verifies the compiled query against the target database and schema WITHOUT committing or altering data.
     */
    public QueryVerificationResponse verifyQuery(QueryVerificationRequest request) {
        long start = System.currentTimeMillis();

        String rawSql = request.getRawQuerySql();
        String processedSql = compileQuery(rawSql, request.getPositionalParameters(), request.getIndexedParameters());

        // Prepare temporary JobDefinition model for DataSourceManager connection resolution
        DataSourceRegistry ds = null;
        if (request.getDatasourceMode() == DataSourceMode.EXTERNAL_DB && request.getTargetDataSourceId() != null) {
            ds = dsRegistryRepo.findById(request.getTargetDataSourceId()).orElse(null);
        }

        JobDefinition tempJob = JobDefinition.builder()
                .jobCode("TEMP_VERIFY")
                .datasourceMode(request.getDatasourceMode())
                .targetSchema(request.getTargetSchema())
                .targetDataSource(ds)
                .build();

        log.info("Verifying query against target schema [{}] in mode [{}]", request.getTargetSchema(), request.getDatasourceMode());

        try (Connection conn = dataSourceManager.getConnectionForJob(tempJob)) {
            String dbProduct = conn.getMetaData().getDatabaseProductName().toLowerCase();
            StringBuilder planOutput = new StringBuilder();

            // Verification Strategy 1: EXPLAIN Plan (Supported by PostgreSQL, MySQL, MariaDB for SELECT, UPDATE, DELETE, INSERT)
            // In PostgreSQL, EXPLAIN plans the query, checks table/column existence and types, WITHOUT executing or modifying data.
            boolean verifiedWithExplain = false;
            String trimmedSql = processedSql.trim();

            if (dbProduct.contains("postgresql") || dbProduct.contains("mysql")) {
                try (Statement stmt = conn.createStatement()) {
                    String explainSql = "EXPLAIN " + trimmedSql;
                    log.debug("Executing dry-run EXPLAIN:\n{}", explainSql);

                    try (ResultSet rs = stmt.executeQuery(explainSql)) {
                        while (rs.next()) {
                            planOutput.append(rs.getString(1)).append("\n");
                        }
                        verifiedWithExplain = true;
                    }
                } catch (Exception ex) {
                    log.debug("EXPLAIN was not supported for this statement type: {}. Falling back to rollback transaction.", ex.getMessage());
                }
            }

            // Verification Strategy 2: Safe Transaction Rollback (Universal fallback)
            if (!verifiedWithExplain) {
                boolean originalAutoCommit = conn.getAutoCommit();
                try {
                    conn.setAutoCommit(false);
                    try (Statement stmt = conn.createStatement()) {
                        stmt.execute(trimmedSql);
                        planOutput.append("Executed successfully within a rollback dry-run transaction.");
                    }
                } finally {
                    conn.rollback();
                    conn.setAutoCommit(originalAutoCommit);
                }
            }

            long duration = System.currentTimeMillis() - start;
            log.info("Query verified successfully in {} ms against schema [{}]", duration, request.getTargetSchema());

            return QueryVerificationResponse.builder()
                    .valid(true)
                    .rawQuerySql(rawSql)
                    .processedQuerySql(processedSql)
                    .targetSchema(request.getTargetSchema())
                    .message("Query verified successfully! Syntax, table, and columns are valid on schema: " + (request.getTargetSchema() != null ? request.getTargetSchema() : "default"))
                    .executionPlan(planOutput.toString().trim())
                    .verificationDurationMs(duration)
                    .build();

        } catch (Exception e) {
            long duration = System.currentTimeMillis() - start;
            log.error("Query verification FAILED against schema [{}] after {} ms: {}", request.getTargetSchema(), duration, e.getMessage());

            return QueryVerificationResponse.builder()
                    .valid(false)
                    .rawQuerySql(rawSql)
                    .processedQuerySql(processedSql)
                    .targetSchema(request.getTargetSchema())
                    .message("Query verification failed: " + e.getMessage())
                    .verificationDurationMs(duration)
                    .build();
        }
    }

    /**
     * Helper to serialize parameters to JSON for audit storage.
     */
    public String serializeParameters(Object parameters) {
        if (parameters == null) {
            return "[]";
        }
        try {
            return objectMapper.writeValueAsString(parameters);
        } catch (JsonProcessingException e) {
            log.warn("Could not serialize query parameters to JSON: {}", e.getMessage());
            return String.valueOf(parameters);
        }
    }
}
