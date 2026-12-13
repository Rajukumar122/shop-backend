package in.maithilart.batch.executor;

import in.maithilart.batch.constant.JobType;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class JobExecutorFactory {

    private final Map<JobType, JobExecutor> executorMap = new ConcurrentHashMap<>();

    public JobExecutorFactory(List<JobExecutor> executors) {
        for (JobExecutor executor : executors) {
            executorMap.put(executor.getSupportedType(), executor);
        }
    }

    public JobExecutor getExecutor(JobType jobType) {
        JobExecutor executor = executorMap.get(jobType);
        if (executor == null) {
            throw new UnsupportedOperationException("No JobExecutor registered for type: " + jobType);
        }
        return executor;
    }
}
