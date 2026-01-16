package com.jodev.userservice.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "userservice")
@Data
public class UsersServiceProperties {

    private Messaging messaging;

    @Data
    public static class Messaging {
        private String usersQueue;
        private Outbox outbox;
    }

    @Data
    public static class Outbox {
        private Integer maxRetries;
        private Integer processingTimeoutMinutes;
        private String pollingIntervalCron;
        private String pollingFailedIntervalCron;
        private Integer cleanupRetentionDays;
        private String cleanupIntervalCron;
    }
}
