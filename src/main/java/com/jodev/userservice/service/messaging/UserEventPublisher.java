package com.jodev.userservice.service.messaging;

import com.jodev.userservice.model.api.UserResponse;
import com.jodev.userservice.config.UsersServiceProperties;
import com.jodev.userservice.model.messaging.UserEvent;
import com.jodev.userservice.model.messaging.UserEventType;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import lombok.val;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class UserEventPublisher {

    private final ObjectMapper objectMapper;
    private final UsersServiceProperties properties;
    private final OutboxService outboxService;

    @Transactional
    public void publishUserCreatedEvent(UserResponse user) {
        publishEvent(UserEventType.CREATED, user);
    }

    @Transactional
    public void publishUserUpdatedEvent(UserResponse user) {
        publishEvent(UserEventType.UPDATED, user);
    }

    @Transactional
    public void publishUserDeletedEvent(UserResponse user) {
        publishEvent(UserEventType.DELETED, user);
    }

    private void publishEvent(UserEventType type, UserResponse userResponse) {
        try {
            val event = new UserEvent(UUID.randomUUID(), type, userResponse.getId(), userResponse, Instant.now());
            String message = objectMapper.writeValueAsString(event);
            outboxService.createMessage(properties.getMessaging().getUsersQueue(), message);
            log.info("Created outbox message for USER_{} event for user: {}", type, userResponse.getId());
        } catch (Exception e) {
            log.error("Error creating outbox message for user {} event for user: {}", type, userResponse.getId(), e);
            throw new RuntimeException("Failed to create outbox message", e);
        }
    }
} 