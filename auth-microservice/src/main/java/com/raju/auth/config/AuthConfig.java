package com.raju.auth.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class AuthConfig {

//    @Bean
//    public WebMvcConfigurer corsConfigurer() {
//        return new WebMvcConfigurer() {
//            @Override
//            public void addCorsMappings(CorsRegistry registry) {
//            	registry.addMapping("/**")
//                .allowedOrigins("http://localhost:3000",
//                                "http://127.0.0.1:5500",
//                                "http://10.185.98.165:5500","http://10.188.184.165:5500","http://10.188.184.165:5501","http://localhost:8003")
//                .allowedMethods("GET","POST","PUT","DELETE","OPTIONS","PATCH")
//                .allowedHeaders("*")
//                .allowCredentials(true);
//            }
//        };
//    }
}
