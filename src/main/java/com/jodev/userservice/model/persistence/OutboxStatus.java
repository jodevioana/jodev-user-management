package com.jodev.userservice.model.persistence;

public enum OutboxStatus {
  PENDING,
  PROCESSING,
  PROCESSED,
  FAILED
}
