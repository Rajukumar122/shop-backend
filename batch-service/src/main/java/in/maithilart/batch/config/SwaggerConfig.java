package in.maithilart.batch.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class SwaggerConfig {

    @Bean
    public OpenAPI batchServiceOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Batch Service - Universal Batch Orchestration Platform")
                        .description("Universal Batch Service with Multi-DB & Multi-Schema support. Handles QUERY_JOB and BEAN_JOB with dynamic scheduling, chunking, and remote microservice invocation.")
                        .version("1.0.0")
                        .contact(new Contact()
                                .name("MaithilArt Engineering Team")
                                .url("https://github.com/Imrudra7")));
    }
}
