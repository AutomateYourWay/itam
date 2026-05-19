package com.itam.itam.common.config;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Provides shared time-related infrastructure beans. */
@Configuration
public class ClockConfig {

    /** Uses UTC consistently for lifecycle and reservation calculations. */
    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }
}
