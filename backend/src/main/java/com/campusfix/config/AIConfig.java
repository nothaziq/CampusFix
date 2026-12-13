package com.campusfix.config;

import com.campusfix.control.AIAnalysisController;
import com.campusfix.control.RoutingController;
import com.campusfix.entity.TicketStatus;
import com.campusfix.gateway.AIServiceGateway;
import com.campusfix.gateway.GeminiAIServiceGateway;
import com.campusfix.gateway.HttpGeminiTransport;
import com.campusfix.gateway.MockAIServiceGateway;
import com.campusfix.repository.TicketRepository;
import java.util.EnumSet;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Creates the AI and routing beans. Gemini is used when GEMINI_API_KEY is set; otherwise
 * the rule-based mock is used, so the app, the tests and the demo still work.
 */
@Configuration
public class AIConfig {

    private static final Logger LOG = LoggerFactory.getLogger(AIConfig.class);

    /** A staff member's load is the number of tickets in these statuses. */
    private static final Set<TicketStatus> ACTIVE_STATUSES =
            EnumSet.of(TicketStatus.ASSIGNED, TicketStatus.IN_PROGRESS, TicketStatus.REOPENED);

    /**
     * Chooses the AI behind the {@link AIServiceGateway} interface. With an API key it is
     * Gemini; without one it is the rule-based mock.
     *
     * @param apiKey the Gemini key from the environment, blank if not set
     * @param model the Gemini model name
     * @return the Gemini gateway if a key is set, otherwise the mock gateway
     */
    @Bean
    public AIServiceGateway aiServiceGateway(
            @Value("${campusfix.gemini.api-key:}") String apiKey,
            @Value("${campusfix.gemini.model:gemini-3.1-flash-lite}") String model) {
        if (apiKey == null || apiKey.isBlank()) {
            LOG.info("GEMINI_API_KEY is not set, using the rule-based mock AI");
            return new MockAIServiceGateway();
        }
        LOG.info("Using the Gemini AI with model {}", model);
        return new GeminiAIServiceGateway(new HttpGeminiTransport(apiKey, model));
    }

    /**
     * Wraps the chosen AI with the timeout and retry rules.
     *
     * @param gateway the AI to call
     * @return the controller that analyses a ticket report
     */
    @Bean
    public AIAnalysisController aiAnalysisController(AIServiceGateway gateway) {
        return new AIAnalysisController(gateway);
    }

    /**
     * Builds the routing controller. A staff member's workload is counted from the tickets
     * that are ASSIGNED, IN_PROGRESS or REOPENED.
     *
     * @param tickets where the open tickets are counted
     * @return the controller that picks a staff member for a ticket
     */
    @Bean
    public RoutingController routingController(TicketRepository tickets) {
        return new RoutingController(staff -> (int) tickets.countByAssigneeUserIdAndStatusIn(
                staff.getUserId(), ACTIVE_STATUSES));
    }
}