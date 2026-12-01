package com.rentaride.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.ZoneId;

@Configuration
public class AppConfig {

    /** One clock for the whole app (injectable and fixable in tests). Uses the configured local zone. */
    @Bean
    public Clock clock(@Value("${rentaride.timezone}") String timezone) {
        return Clock.system(ZoneId.of(timezone));
    }
}
