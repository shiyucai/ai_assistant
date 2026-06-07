package com.example.lifeassistant.module.chat.llm;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "app.ai.deepseek")
public class DeepSeekProperties {

    private boolean enabled = true;
    private String apiKey;
    private String baseUrl = "https://api.deepseek.com";
    private String model = "deepseek-v4-flash";
    private Integer maxTokens = 1000;
    private Double temperature = 0.7;
}
