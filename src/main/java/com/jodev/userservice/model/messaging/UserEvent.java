package com.jodev.userservice.model.messaging;

import com.jodev.userservice.model.api.UserResponse;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import java.time.Instant;
import java.util.UUID;

@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public record UserEvent(UUID eventId, UserEventType type, UUID userId, UserResponse user, Instant eventTime) {}
