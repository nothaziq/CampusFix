package com.campusfix.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Turns on Spring's scheduler, which runs the hourly auto-close job. */
@Configuration
@EnableScheduling
public class SchedulingConfig {
}
