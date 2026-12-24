package com.frontline.tickets.config;

import java.time.Clock;
import java.time.ZoneId;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ClockConfig {

    // Event start times have no time zone. They are local times in this zone.
    @Bean
    public Clock clock(@Value("${tickets.time-zone}") ZoneId timeZone) {
        return Clock.system(timeZone);
    }
}
