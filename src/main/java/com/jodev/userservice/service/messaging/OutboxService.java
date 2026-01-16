package com.jodev.userservice.service.messaging;

import com.jodev.userservice.model.persistence.OutboxMessage;
import com.jodev.userservice.model.persistence.OutboxStatus;
import com.jodev.userservice.persistence.OutboxDao;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class OutboxService {

    private final OutboxDao outboxDao;

    @Transactional
    public void createMessage(String destination, String payload) {
        OutboxMessage message = OutboxMessage.builder()
                .destination(destination)
                .payload(payload)
                .createdAt(Instant.now())
                .status(OutboxStatus.PENDING)
                .retryCount(0)
                .build();

        outboxDao.save(message);
        log.debug("Created outbox message: {}", message.getId());
    }

    @Transactional
    public void markAsProcessed(OutboxMessage message) {
        message.setStatus(OutboxStatus.PROCESSED);
        message.setProcessedAt(Instant.now());
        outboxDao.save(message);
        log.debug("Marked message {} as processed", message.getId());
    }

    @Transactional
    public void markAsFailed(OutboxMessage message, String errorMessage) {
        message.setStatus(OutboxStatus.FAILED);
        message.setErrorMessage(errorMessage);
        message.setRetryCount(message.getRetryCount() + 1);
        message.setProcessedAt(Instant.now());
        outboxDao.save(message);
        log.debug("Marked message {} as failed: {}", message.getId(), errorMessage);
    }

    @Transactional
    public void markAsProcessing(OutboxMessage message) {
        message.setStatus(OutboxStatus.PROCESSING);
        message.setProcessedAt(Instant.now());
        outboxDao.save(message);
        log.debug("Marked message {} as processing", message.getId());
    }

}
