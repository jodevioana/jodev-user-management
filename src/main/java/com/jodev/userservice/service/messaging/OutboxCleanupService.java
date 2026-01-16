package com.jodev.userservice.service.messaging;

import com.jodev.userservice.config.UsersServiceProperties;
import com.jodev.userservice.model.persistence.OutboxStatus;
import com.jodev.userservice.persistence.OutboxDao;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Service
@Slf4j
@RequiredArgsConstructor
public class OutboxCleanupService {

    private final OutboxDao outboxDao;
    private final UsersServiceProperties properties;

    @Scheduled(cron = "#{@usersServiceProperties.messaging.outbox.cleanupIntervalCron}")
    @Transactional
    public void cleanupOldMessages() {
        log.info("Starting cleanup of old outbox messages");
        
        Instant cutoffTime = Instant.now()
                .minus(properties.getMessaging().getOutbox().getCleanupRetentionDays(), ChronoUnit.DAYS);

        // Clean up processed messages
        outboxDao.deleteOldMessages(cutoffTime, OutboxStatus.PROCESSED);
        
        // Clean up failed messages
        outboxDao.deleteOldMessages(cutoffTime, OutboxStatus.FAILED);
        
        log.info("Completed cleanup of old outbox messages");
    }
}