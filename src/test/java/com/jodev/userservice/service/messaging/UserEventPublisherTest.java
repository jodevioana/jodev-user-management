package com.jodev.userservice.service.messaging;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

import com.jodev.userservice.model.api.UserResponse;
import com.jodev.userservice.config.UsersServiceProperties;
import com.jodev.userservice.config.UsersServiceProperties.Messaging;
import com.jodev.userservice.model.messaging.UserEvent;
import com.jodev.userservice.model.messaging.UserEventType;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.UUID;

@ExtendWith(MockitoExtension.class)
class UserEventPublisherTest {

    @Mock
    private ObjectMapper objectMapper;

    @Mock
    private UsersServiceProperties properties;

    @Mock
    private Messaging messaging;

    @Mock
    private OutboxService outboxService;

    private UserEventPublisher publisher;
    private static final String QUEUE_NAME = "users.queue";
    private static final UUID USER_ID = UUID.randomUUID();
    private static final Instant NOW = Instant.now();

    @BeforeEach
    void setUp() {
        lenient().when(properties.getMessaging()).thenReturn(messaging);
        lenient().when(messaging.getUsersQueue()).thenReturn(QUEUE_NAME);
        publisher = new UserEventPublisher(objectMapper, properties, outboxService);
    }

    @Test
    void publishUserCreatedEvent_ShouldCreateOutboxMessage() throws Exception {
        UserResponse user = createUserResponse();
        String serializedEvent = mockEventSerialization(UserEventType.CREATED, user);

        publisher.publishUserCreatedEvent(user);

        verify(outboxService).createMessage(eq(QUEUE_NAME), eq(serializedEvent));
    }

    @Test
    void publishUserUpdatedEvent_ShouldCreateOutboxMessage() throws Exception {
        UserResponse user = createUserResponse();
        String serializedEvent = mockEventSerialization(UserEventType.UPDATED, user);

        publisher.publishUserUpdatedEvent(user);

        verify(outboxService).createMessage(eq(QUEUE_NAME), eq(serializedEvent));
    }

    @Test
    void publishUserDeletedEvent_ShouldCreateOutboxMessage() throws Exception {
        UserResponse user = createUserResponse();
        String serializedEvent = mockEventSerialization(UserEventType.DELETED, user);

        publisher.publishUserDeletedEvent(user);

        verify(outboxService).createMessage(eq(QUEUE_NAME), eq(serializedEvent));
    }

    @Test
    void publishEvent_WhenSerializationFails_ShouldThrowException() throws Exception {
        UserResponse user = createUserResponse();
        RuntimeException serializationError = new RuntimeException("Serialization failed");
        when(objectMapper.writeValueAsString(any(UserEvent.class))).thenThrow(serializationError);

        assertThatThrownBy(() -> publisher.publishUserCreatedEvent(user))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("Failed to create outbox message")
                .hasCause(serializationError);

        verify(outboxService, never()).createMessage(anyString(), anyString());
    }

    private String mockEventSerialization(UserEventType eventType, UserResponse user) throws Exception {
        String serializedEvent = String.format(
            """
                {
                    "eventId":"%s",
                    "type":"%s",
                    "userId":"%s",
                    "user": {
                        "id":"%s",
                        "first_name":"John",
                        "last_name":"Doe",
                        "nickname":"johndoe",
                        "email":"test@example.com",
                        "country":"RO",
                        "created_at":"%s",
                        "updated_at":"%s"
                    },
                    "eventTime":"%s"}
            """,
            UUID.randomUUID(), eventType, user.getId(), user.getId(), user.getCreatedAt(), user.getUpdatedAt(), NOW
        );
        when(objectMapper.writeValueAsString(any(UserEvent.class))).thenReturn(serializedEvent);
        return serializedEvent;
    }

    private UserResponse createUserResponse() {
        return UserResponse.builder()
                .id(USER_ID)
                .email("test@example.com")
                .firstName("John")
                .lastName("Doe")
                .nickname("johndoe")
                .country("RO")
                .createdAt(NOW)
                .updatedAt(NOW)
                .build();
    }
}