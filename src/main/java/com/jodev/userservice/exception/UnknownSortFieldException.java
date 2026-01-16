package com.jodev.userservice.exception;

public class UnknownSortFieldException extends RuntimeException {
  public UnknownSortFieldException(String message) {
    super(message);
  }
}
