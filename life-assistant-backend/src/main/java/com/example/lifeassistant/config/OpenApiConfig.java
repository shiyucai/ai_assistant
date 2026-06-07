package com.example.lifeassistant.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI lifeAssistantOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Life Assistant API")
                        .description("基于 RAG 与 Agent 的移动端 AI 生活助理系统后端接口")
                        .version("0.1.0"));
    }
}
