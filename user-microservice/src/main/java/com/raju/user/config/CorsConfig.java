package com.raju.user.config;

import org.springframework.context.annotation.Configuration;

/**
 * CORS is managed centrally at the API Gateway. Leaving a separate restrictive
 * WebMvcConfigurer here causes downstream 403 "Invalid CORS request" errors for
 * valid gateway-allowed origins (including customer lookup/upsert requests).
 */
@Configuration
public class CorsConfig {
}
