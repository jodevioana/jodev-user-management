package com.jodev.userservice.service.messaging;

import com.jodev.userservice.config.UsersServiceProperties;
import com.jodev.userservice.model.persistence.OutboxMessage;
import com.jodev.userservice.model.persistence.OutboxStatus;
import com.jodev.userservice.persistence.OutboxDao;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Slf4j
public class OutboxProcessor {

    private final OutboxDao outboxDao;
    private final OutboxService outboxService;
    private final RabbitTemplate rabbitTemplate;
    private final UsersServiceProperties properties;

    @Scheduled(cron = "#{@usersServiceProperties.messaging.outbox.pollingIntervalCron}")
    @Transactional
    public void processPendingMessages() {
        Instant threshold = retryThreshold();
        processMessages(OutboxStatus.PENDING, threshold);
        processMessages(OutboxStatus.PROCESSING, threshold);
    }

    @Scheduled(cron = "#{@usersServiceProperties.messaging.outbox.pollingFailedIntervalCron}")
    @Transactional
    public void processFailedMessages() {
        processMessages(OutboxStatus.FAILED, retryThreshold());
    }

    private void processMessages(OutboxStatus status, Instant thresholdTime) {
        try {
            var messagesToProcess = outboxDao.findMessagesForProcessing(
                status,
                thresholdTime,
                properties.getMessaging().getOutbox().getMaxRetries()
            );

            if (!messagesToProcess.isEmpty()) {
                log.info("{} messages with status {} to process", messagesToProcess.size(), status);
                messagesToProcess.forEach(this::processMessage);
            }
        } catch (Exception e) {
            log.error("Error processing messages with status {}", status, e);
        }
    }

    private Instant retryThreshold() {
        return Instant.now().minus(
            properties.getMessaging().getOutbox().getProcessingTimeoutMinutes(),
            ChronoUnit.MINUTES
        );
    }

    private void processMessage(OutboxMessage message) {
        try {
            outboxService.markAsProcessing(message);
            rabbitTemplate.convertAndSend(message.getDestination(), message.getPayload());
            outboxService.markAsProcessed(message);

            log.debug("Successfully processed message: {}", message.getId());
        } catch (Exception e) {
            log.error("Failed to process message: {}", message.getId(), e);
            outboxService.markAsFailed(message, e.getMessage());
        }
    }
}
