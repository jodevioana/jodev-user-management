package com.jodev.userservice.service;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.*;

class PasswordEncoderServiceTest {
    private final PasswordEncoderService passwordEncoderService = new PasswordEncoderService();

    @Test
    void encodePassword_ShouldReturnHashedPassword() {
        String raw = "myPassword123";
        String encoded = passwordEncoderService.encodePassword(raw);
        assertThat(encoded).isNotBlank().isNotEqualTo(raw);
    }

    @Test
    void matches_ShouldReturnTrueForCorrectPassword() {
        String raw = "myPassword123";
        String encoded = passwordEncoderService.encodePassword(raw);
        assertThat(passwordEncoderService.matches(raw, encoded)).isTrue();
    }

    @Test
    void matches_ShouldReturnFalseForIncorrectPassword() {
        String encoded = passwordEncoderService.encodePassword("rightPassword");
        assertThat(passwordEncoderService.matches("wrongPassword", encoded)).isFalse();
    }
}