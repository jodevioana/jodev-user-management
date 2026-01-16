package com.jodev.userservice.persistence;

import com.jodev.userservice.config.TestConfig;
import com.jodev.userservice.model.persistence.OutboxMessage;
import com.jodev.userservice.model.persistence.OutboxStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@Import(TestConfig.class)
@ActiveProfiles("test")
class OutboxDaoTest {

    @Autowired
    private OutboxDao outboxDao;

    private OutboxMessage createMessage(String destination, OutboxStatus status, Instant createdAt, Instant processedAt, int retryCount) {
        return OutboxMessage.builder()
                .destination(destination)
                .payload("{\"test\":\"data\"}")
                .status(status)
                .createdAt(createdAt)
                .processedAt(processedAt)
                .retryCount(retryCount)
                .build();
    }

    @BeforeEach
    void setUp() {
        outboxDao.deleteAll();
    }

    @Test
    void findMessagesForProcessing_ShouldReturnUnprocessedMessages() {
        Instant now = Instant.now();
        Instant cutoffTime = now.minus(1, ChronoUnit.HOURS);
        
        OutboxMessage message1 = createMessage("queue1", OutboxStatus.PENDING, now.minus(2, ChronoUnit.HOURS), null, 0);
        OutboxMessage message2 = createMessage("queue2", OutboxStatus.PENDING, now.minus(1, ChronoUnit.HOURS), null, 1);
        OutboxMessage message3 = createMessage("queue3", OutboxStatus.PROCESSED, now.minus(2, ChronoUnit.HOURS), now, 0);
        OutboxMessage message4 = createMessage("queue4", OutboxStatus.PENDING, now.minus(2, ChronoUnit.HOURS), now.minus(2, ChronoUnit.HOURS), 3);
        
        outboxDao.saveAll(List.of(message1, message2, message3, message4));

        List<OutboxMessage> result = outboxDao.findMessagesForProcessing(OutboxStatus.PENDING, cutoffTime, 2);

        assertThat(result).hasSize(2)
                .extracting("destination")
                .containsExactly("queue1", "queue2");
    }

    @Test
    @Transactional
    void deleteOldMessages_ShouldRemoveOldCompletedMessages() {
        Instant now = Instant.now();
        Instant cutoffTime = now.minus(24, ChronoUnit.HOURS);
        
        OutboxMessage oldCompleted = createMessage("queue1", OutboxStatus.PROCESSED, now.minus(48, ChronoUnit.HOURS), now.minus(47, ChronoUnit.HOURS), 0);
        OutboxMessage recentCompleted = createMessage("queue2", OutboxStatus.PROCESSED, now.minus(12, ChronoUnit.HOURS), now.minus(11, ChronoUnit.HOURS), 0);
        OutboxMessage oldPending = createMessage("queue3", OutboxStatus.PENDING, now.minus(48, ChronoUnit.HOURS), null, 0);
        
        outboxDao.saveAll(List.of(oldCompleted, recentCompleted, oldPending));

        outboxDao.deleteOldMessages(cutoffTime, OutboxStatus.PROCESSED);

        List<OutboxMessage> remainingMessages = outboxDao.findAll();
        assertThat(remainingMessages).hasSize(2)
                .extracting("destination")
                .containsExactlyInAnyOrder("queue2", "queue3");
    }
}