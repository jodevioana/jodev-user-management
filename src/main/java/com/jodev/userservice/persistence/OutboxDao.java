package com.jodev.userservice.persistence;

import com.jodev.userservice.model.persistence.OutboxMessage;
import com.jodev.userservice.model.persistence.OutboxStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.List;

@Repository
public interface OutboxDao extends JpaRepository<OutboxMessage, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT m
        FROM OutboxMessage m
        WHERE m.status = :status
            AND (m.processedAt IS NULL OR m.processedAt < :cutoffTime)
            AND m.retryCount < :maxRetries
        ORDER BY m.createdAt ASC
    """)
    List<OutboxMessage> findMessagesForProcessing(
            @Param("status") OutboxStatus status,
            @Param("cutoffTime") Instant cutoffTime,
            @Param("maxRetries") int maxRetries
    );

    @Modifying
    @Query("DELETE FROM OutboxMessage m WHERE m.createdAt < :cutoffTime AND m.status = :status")
    void deleteOldMessages(
            @Param("cutoffTime") Instant cutoffTime,
            @Param("status") OutboxStatus status
    );
}