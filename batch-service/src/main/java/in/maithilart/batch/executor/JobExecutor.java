package in.maithilart.batch.executor;

import in.maithilart.batch.constant.JobType;
import in.maithilart.batch.entity.JobDefinition;
import in.maithilart.batch.entity.JobExecutionRecord;

import java.util.Map;

/**
 * Pluggable Execution Strategy for Batch Jobs.
 */
public interface JobExecutor {

    /**
     * Executes the given job instance with resolved runtime parameters.
     */
    void execute(JobDefinition job, JobExecutionRecord execution, Map<String, Object> parameters) throws Exception;

    /**
     * The JobType supported by this executor.
     */
    JobType getSupportedType();
}
