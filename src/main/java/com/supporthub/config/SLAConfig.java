package com.supporthub.config;

import java.time.Duration;
import java.util.EnumMap;
import java.util.Map;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.supporthub.enums.TicketPriority;

@Configuration
public class SLAConfig {

    @Bean
    public Map<TicketPriority, Map<String, Duration>> slaTargets() {

        Map<TicketPriority, Map<String, Duration>> targets =
                new EnumMap<>(TicketPriority.class);

        // CRITICAL: 15 minutes response, 2 hours resolution
        targets.put(TicketPriority.CRITICAL, Map.of(
                "response", Duration.ofMinutes(15),
                "resolution", Duration.ofHours(2)
        ));

        // HIGH: 30 minutes response, 4 hours resolution
        targets.put(TicketPriority.HIGH, Map.of(
                "response", Duration.ofMinutes(30),
                "resolution", Duration.ofHours(4)
        ));

        // MEDIUM: 2 hours response, 8 hours resolution
        targets.put(TicketPriority.MEDIUM, Map.of(
                "response", Duration.ofHours(2),
                "resolution", Duration.ofHours(8)
        ));

        // LOW: 4 hours response, 24 hours resolution
        targets.put(TicketPriority.LOW, Map.of(
                "response", Duration.ofHours(4),
                "resolution", Duration.ofHours(24)
        ));

        return targets;
    }
}