package com.jodev.userservice.model.api;

import com.jodev.userservice.api.validation.CountryCode;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Builder;
import lombok.Value;

@Value
@Builder(toBuilder = true)
public class CreateUserRequest {

    @NotBlank(message = "First name is required")
    @Size(max = 100, message = "First name must be less than 100 characters")
    String firstName;

    @NotBlank(message = "Last name is required")
    @Size(max = 100, message = "Last name must be less than 100 characters")
    String lastName;

    @Size(max = 100, message = "Nickname must be less than 100 characters")
    String nickname;

    @NotBlank(message = "Password is required")
    @Size(min = 8, message = "Password must be at least 8 characters")
    String password;

    @NotBlank(message = "Email is required")
    @Email(message = "Email should be valid")
    String email;

    @CountryCode
    @NotBlank(message = "Country is required")
    String country;
} 