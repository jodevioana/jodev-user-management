package com.jodev.userservice.service.messaging;

import com.jodev.userservice.config.UsersServiceProperties;
import com.jodev.userservice.model.persistence.OutboxStatus;
import com.jodev.userservice.persistence.OutboxDao;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;


import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OutboxCleanupServiceTest {

    @Mock
    private OutboxDao outboxDao;

    @Mock
    private UsersServiceProperties properties;

    @Mock
    private UsersServiceProperties.Messaging messaging;

    @Mock
    private UsersServiceProperties.Outbox outbox;

    private OutboxCleanupService outboxCleanupService;

    @BeforeEach
    void setUp() {
        when(properties.getMessaging()).thenReturn(messaging);
        when(messaging.getOutbox()).thenReturn(outbox);
        when(outbox.getCleanupRetentionDays()).thenReturn(7);

        outboxCleanupService = new OutboxCleanupService(outboxDao, properties);
    }

    @Test
    void cleanupOldMessages_ShouldDeleteProcessedAndFailedMessages() {
        outboxCleanupService.cleanupOldMessages();

        verify(outboxDao).deleteOldMessages(any(Instant.class), eq(OutboxStatus.PROCESSED));
        verify(outboxDao).deleteOldMessages(any(Instant.class), eq(OutboxStatus.FAILED));
    }
}