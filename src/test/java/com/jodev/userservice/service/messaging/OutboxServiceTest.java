package com.jodev.userservice.service.messaging;

import com.jodev.userservice.model.persistence.OutboxMessage;
import com.jodev.userservice.model.persistence.OutboxStatus;
import com.jodev.userservice.persistence.OutboxDao;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OutboxServiceTest {

    @Mock
    private OutboxDao outboxDao;

    @Captor
    private ArgumentCaptor<OutboxMessage> messageCaptor;

    private OutboxService outboxService;

    @BeforeEach
    void setUp() {
        outboxService = new OutboxService(outboxDao);
    }

    @Test
    void createMessage_ShouldSaveMessageWithCorrectProperties() {
        String destination = "test.queue";
        String payload = "test payload";
        when(outboxDao.save(any())).thenAnswer(i -> i.getArgument(0));

        outboxService.createMessage(destination, payload);

        verify(outboxDao).save(messageCaptor.capture());
        OutboxMessage savedMessage = messageCaptor.getValue();
        assertThat(savedMessage.getDestination()).isEqualTo(destination);
        assertThat(savedMessage.getPayload()).isEqualTo(payload);
        assertThat(savedMessage.getStatus()).isEqualTo(OutboxStatus.PENDING);
        assertThat(savedMessage.getRetryCount()).isZero();
        assertThat(savedMessage.getCreatedAt()).isNotNull();
    }

    @Test
    void markAsProcessed_ShouldUpdateMessageStatus() {
        OutboxMessage message = new OutboxMessage();
        when(outboxDao.save(any())).thenAnswer(i -> i.getArgument(0));

        outboxService.markAsProcessed(message);

        verify(outboxDao).save(messageCaptor.capture());
        OutboxMessage savedMessage = messageCaptor.getValue();
        assertThat(savedMessage.getStatus()).isEqualTo(OutboxStatus.PROCESSED);
        assertThat(savedMessage.getProcessedAt()).isNotNull();
    }

    @Test
    void markAsFailed_ShouldUpdateMessageStatusAndIncrementRetryCount() {
        OutboxMessage message = new OutboxMessage();
        message.setRetryCount(1);
        String errorMessage = "Test error";
        when(outboxDao.save(any())).thenAnswer(i -> i.getArgument(0));

        outboxService.markAsFailed(message, errorMessage);

        verify(outboxDao).save(messageCaptor.capture());
        OutboxMessage savedMessage = messageCaptor.getValue();
        assertThat(savedMessage.getStatus()).isEqualTo(OutboxStatus.FAILED);
        assertThat(savedMessage.getErrorMessage()).isEqualTo(errorMessage);
        assertThat(savedMessage.getRetryCount()).isEqualTo(2);
        assertThat(savedMessage.getProcessedAt()).isNotNull();
    }

    @Test
    void markAsProcessing_ShouldUpdateStatusAndTimestamp() {
        OutboxMessage message = new OutboxMessage();
        when(outboxDao.save(any())).thenAnswer(i -> i.getArgument(0));

        outboxService.markAsProcessing(message);

        verify(outboxDao).save(messageCaptor.capture());
        OutboxMessage savedMessage = messageCaptor.getValue();
        assertThat(savedMessage.getStatus()).isEqualTo(OutboxStatus.PROCESSING);
        assertThat(savedMessage.getProcessedAt()).isNotNull();
    }
}
