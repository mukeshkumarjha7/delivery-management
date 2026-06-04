package io.github.mukesh.deliverymanagement.gps;

import org.quartz.CronScheduleBuilder;
import org.quartz.JobBuilder;
import org.quartz.JobDetail;
import org.quartz.Trigger;
import org.quartz.TriggerBuilder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Quartz configuration for the GPS flush job.
 *
 * Uses Spring Boot's auto-configured in-memory Quartz scheduler
 * (no JDBC job store needed — job state does not need to survive restarts).
 *
 * To switch to JDBC persistence add to application.properties:
 *   spring.quartz.job-store-type=jdbc
 *   spring.quartz.jdbc.initialize-schema=always
 */
@Configuration
public class GpsQuartzConfig {

    @Value("${gps.flush.cron:0 */5 * * * ?}")
    private String flushCron;

    @Bean
    public JobDetail gpsFlushJobDetail() {
        return JobBuilder.newJob(GpsFlushJob.class)
                .withIdentity("gpsFlushJob", "gps")
                .withDescription("Flushes buffered GPS pings from Redis to the database")
                .storeDurably()
                .build();
    }

    @Bean
    public Trigger gpsFlushTrigger(JobDetail gpsFlushJobDetail) {
        return TriggerBuilder.newTrigger()
                .forJob(gpsFlushJobDetail)
                .withIdentity("gpsFlushTrigger", "gps")
                .withSchedule(CronScheduleBuilder.cronSchedule(flushCron))
                .build();
    }
}
