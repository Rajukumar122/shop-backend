package in.maithilart.batch.demo;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Sample test beans demonstrating BEAN_JOB (INTERNAL mode) execution.
 */
@Component("sampleBatchTasks")
public class SampleBatchTasks {

    private static final Logger log = LoggerFactory.getLogger(SampleBatchTasks.class);

    /**
     * Test task accepting dynamic runtime parameters.
     */
    public String archiveExpiredCoupons(Map<String, Object> params) {
        log.info(">>> Running archiveExpiredCoupons with runtime parameters: {}", params);
        // Business logic here...
        return "Successfully archived expired coupons. Processed params: " + params.size();
    }

    /**
     * Parameterless maintenance task.
     */
    public String syncProductCategories() {
        log.info(">>> Running syncProductCategories maintenance task...");
        return "Product categories successfully synchronized.";
    }
}
