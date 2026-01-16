package com.jodev.userservice.model.api;

import com.jodev.userservice.model.persistence.UserEntity;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import java.time.Instant;
import java.util.UUID;
import lombok.Builder;
import lombok.Value;

@Value
@Builder(toBuilder = true)
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public class UserResponse {

    UUID id;
    String firstName;
    String lastName;
    String nickname;
    String email;
    String country;

    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss.SSXXX", timezone = "UTC")
    Instant createdAt;

    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss.SSXXX", timezone = "UTC")
    Instant updatedAt;

    public static UserResponse fromUserEntity(UserEntity userEntity) {
        return UserResponse.builder()
            .id(userEntity.getId())
            .firstName(userEntity.getFirstName())
            .lastName(userEntity.getLastName())
            .nickname(userEntity.getNickname())
            .email(userEntity.getEmail())
            .country(userEntity.getCountry())
            .createdAt(userEntity.getCreatedAt())
            .updatedAt(userEntity.getUpdatedAt())
            .build();
    }
} 