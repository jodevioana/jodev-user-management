package com.jodev.userservice.model.api;

import com.jodev.userservice.api.validation.CountryCode;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;
import lombok.Builder;
import lombok.Value;

@Value
@Builder(toBuilder = true)
public class UpdateUserRequest {

    @Size(max = 100, message = "First name must be less than 100 characters")
    String firstName;

    @Size(max = 100, message = "Last name must be less than 100 characters")
    String lastName;

    @Size(max = 100, message = "Nickname must be less than 100 characters")
    String nickname;

    @Size(min = 8, message = "Password must be at least 8 characters")
    String password;

    @Email(message = "Email should be valid")
    String email;

    @CountryCode
    String country;
} 