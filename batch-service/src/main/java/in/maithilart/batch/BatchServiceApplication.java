package in.maithilart.batch;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
@EnableAsync
public class BatchServiceApplication {

    private static final Logger log = LoggerFactory.getLogger(BatchServiceApplication.class);

    public static void main(String[] args) {
        SpringApplication.run(BatchServiceApplication.class, args);
    }

    @EventListener(ApplicationReadyEvent.class)
    public void onStartup() {
        log.info("====================================================================");
        log.info("Batch Service is successfully running!");
        log.info("Universal Multi-DB & Multi-Schema Batch Orchestrator Initialized.");
        log.info("Swagger Documentation: http://localhost:8085/swagger-ui.html");
        log.info("====================================================================");
    }
}
