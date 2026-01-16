package com.jodev.userservice.service.messaging;

import com.jodev.userservice.config.UsersServiceProperties;
import com.jodev.userservice.model.persistence.OutboxMessage;
import com.jodev.userservice.model.persistence.OutboxStatus;
import com.jodev.userservice.persistence.OutboxDao;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OutboxProcessorTest {

    @Mock
    private OutboxDao outboxDao;

    @Mock
    private OutboxService outboxService;

    @Mock
    private RabbitTemplate rabbitTemplate;

    private OutboxProcessor outboxProcessor;

    @BeforeEach
    void setUp() {
        UsersServiceProperties properties = new UsersServiceProperties();
        UsersServiceProperties.Messaging messaging = new UsersServiceProperties.Messaging();
        UsersServiceProperties.Outbox outbox = new UsersServiceProperties.Outbox();
        outbox.setMaxRetries(3);
        outbox.setProcessingTimeoutMinutes(5);
        messaging.setOutbox(outbox);
        properties.setMessaging(messaging);

        outboxProcessor = new OutboxProcessor(outboxDao, outboxService, rabbitTemplate, properties);
    }

    @Test
    void processPendingMessages_ShouldProcessPendingMessages() {
        OutboxMessage message = createTestMessage();
        when(outboxDao.findMessagesForProcessing(eq(OutboxStatus.PENDING), any(), anyInt()))
                .thenReturn(List.of(message));
        when(outboxDao.findMessagesForProcessing(eq(OutboxStatus.PROCESSING), any(), anyInt()))
                .thenReturn(List.of());

        outboxProcessor.processPendingMessages();

        verify(outboxService).markAsProcessing(message);
        verify(rabbitTemplate).convertAndSend(message.getDestination(), message.getPayload());
        verify(outboxService).markAsProcessed(message);
        verify(outboxDao).findMessagesForProcessing(eq(OutboxStatus.PROCESSING), any(), anyInt());
    }

    @Test
    void processPendingMessages_WhenPublishingFails_ShouldMarkAsFailed() {
        OutboxMessage message = createTestMessage();
        when(outboxDao.findMessagesForProcessing(eq(OutboxStatus.PENDING), any(), anyInt()))
                .thenReturn(List.of(message));
        doThrow(new RuntimeException("Failed to publish")).when(rabbitTemplate)
                .convertAndSend(anyString(), anyString());

        outboxProcessor.processPendingMessages();

        verify(outboxService).markAsProcessing(message);
        verify(outboxService).markAsFailed(eq(message), anyString());
    }

    @Test
    void processPendingMessages_ShouldReprocessStuckProcessingMessages() {
        OutboxMessage processingMessage = createTestMessage();
        processingMessage.setStatus(OutboxStatus.PROCESSING);

        when(outboxDao.findMessagesForProcessing(eq(OutboxStatus.PENDING), any(), anyInt()))
            .thenReturn(List.of());
        when(outboxDao.findMessagesForProcessing(eq(OutboxStatus.PROCESSING), any(), anyInt()))
            .thenReturn(List.of(processingMessage));

        outboxProcessor.processPendingMessages();

        verify(outboxService).markAsProcessing(processingMessage);
        verify(outboxService).markAsProcessed(processingMessage);
    }

    @Test
    void processFailedMessages_ShouldProcessPendingMessages() {
        OutboxMessage message = createTestMessage();
        when(outboxDao.findMessagesForProcessing(eq(OutboxStatus.FAILED), any(), anyInt()))
            .thenReturn(List.of(message));

        outboxProcessor.processFailedMessages();

        verify(outboxService).markAsProcessing(message);
        verify(rabbitTemplate).convertAndSend(message.getDestination(), message.getPayload());
        verify(outboxService).markAsProcessed(message);
    }

    @Test
    void processFailedMessages_WhenPublishingFails_ShouldMarkAsFailed() {
        OutboxMessage message = createTestMessage();
        when(outboxDao.findMessagesForProcessing(eq(OutboxStatus.FAILED), any(), anyInt()))
            .thenReturn(List.of(message));
        doThrow(new RuntimeException("Failed to publish")).when(rabbitTemplate)
            .convertAndSend(anyString(), anyString());

        outboxProcessor.processFailedMessages();

        verify(outboxService).markAsProcessing(message);
        verify(outboxService).markAsFailed(eq(message), anyString());
    }

    @Test
    void processFailedMessages_ShouldUseProcessingTimeoutForRetryCutoff() {
        ArgumentCaptor<Instant> cutoffCaptor = ArgumentCaptor.forClass(Instant.class);
        when(outboxDao.findMessagesForProcessing(eq(OutboxStatus.FAILED), cutoffCaptor.capture(), anyInt()))
            .thenReturn(List.of());

        outboxProcessor.processFailedMessages();

        Instant expectedCutoff = Instant.now().minus(5, ChronoUnit.MINUTES);
        assertThat(cutoffCaptor.getValue()).isCloseTo(expectedCutoff, within(2, ChronoUnit.SECONDS));
    }

    private OutboxMessage createTestMessage() {
        return OutboxMessage.builder()
                .id(1L)
                .destination("test.queue")
                .payload("test payload")
                .status(OutboxStatus.PENDING)
                .createdAt(Instant.now())
                .retryCount(0)
                .build();
    }
}
