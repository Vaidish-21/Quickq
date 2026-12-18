package com.quickq.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import java.time.Clock;
import java.time.ZoneId;

@Configuration
@EnableAsync
public class AppConfig {
    /** All "today" / "now" calculations use the institute's time zone, not the server's. */
    @Bean
    Clock clock(@Value("${quickq.timezone:Asia/Kolkata}") String zone) { return Clock.system(ZoneId.of(zone)); }
}
