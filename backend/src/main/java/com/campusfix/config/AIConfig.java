package com.campusfix.config;

import com.campusfix.control.AIAnalysisController;
import com.campusfix.gateway.AIServiceGateway;
import com.campusfix.gateway.MockAIServiceGateway;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Creates the AI beans. The rule-based mock is used until the Gemini gateway is added. */
@Configuration
public class AIConfig {

    @Bean
    public AIServiceGateway aiServiceGateway() {
        return new MockAIServiceGateway();
    }

    @Bean
    public AIAnalysisController aiAnalysisController(AIServiceGateway gateway) {
        return new AIAnalysisController(gateway);
    }
}