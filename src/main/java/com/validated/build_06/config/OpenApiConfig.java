package com.validated.build_06.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI registrationOpenAPI() {
        return new OpenAPI().info(new Info()
                .title("Course Registration API")
                .version("v1")
                .description("Week 06 deliverable — validation, ProblemDetail, pagination, OpenAPI."));
    }
}