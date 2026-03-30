package com.tour.exception;

/** 触发接口限流 */
public class RateLimitException extends RuntimeException {

  public RateLimitException(String message) {
    super(message);
  }
}
