package com.overmild.mugs.configs;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.ZoneId;

@Configuration
public class ClockConfig {

    /**
     * Timestamps are stored and returned as UTC instants; the zone only decides which date "today" is
     * when a fill is logged without one.
     */
    @Bean
    public Clock clock(@Value("${app.time-zone:America/New_York}") String timeZone) {
        return Clock.system(ZoneId.of(timeZone));
    }
}
