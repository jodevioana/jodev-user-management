package com.jodev.userservice.model.api;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Builder;

import java.time.Instant;
import java.util.List;
import lombok.Value;

@Value
@Builder
public class ApiError {
    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss.SSXXX", timezone = "UTC")
    Instant timestamp;
    int status;
    String error;
    String message;
    List<String> details;
    String path;
}