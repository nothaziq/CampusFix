package com.campusfix.config;

import com.campusfix.control.AIAnalysisController;
import com.campusfix.control.RoutingController;
import com.campusfix.entity.TicketStatus;
import com.campusfix.gateway.AIServiceGateway;
import com.campusfix.gateway.MockAIServiceGateway;
import com.campusfix.repository.TicketRepository;
import java.util.EnumSet;
import java.util.Set;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Creates the AI and routing beans. The rule-based mock is used until Gemini is added. */
@Configuration
public class AIConfig {

    /** A staff member's load is the number of tickets in these statuses. */
    private static final Set<TicketStatus> ACTIVE_STATUSES =
            EnumSet.of(TicketStatus.ASSIGNED, TicketStatus.IN_PROGRESS, TicketStatus.REOPENED);

    @Bean
    public AIServiceGateway aiServiceGateway() {
        return new MockAIServiceGateway();
    }

    @Bean
    public AIAnalysisController aiAnalysisController(AIServiceGateway gateway) {
        return new AIAnalysisController(gateway);
    }

    @Bean
    public RoutingController routingController(TicketRepository tickets) {
        return new RoutingController(staff -> (int) tickets.countByAssigneeUserIdAndStatusIn(
                staff.getUserId(), ACTIVE_STATUSES));
    }
}