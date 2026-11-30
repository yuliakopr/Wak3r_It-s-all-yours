package com.wak3r.app.domain;

/**
 * Exception used for SMS sending errors.
 * This is a checked exception so the caller must handle or declare it.
 */
public class SmsSendException extends Exception {

  /** Constructor with message only */
  public SmsSendException(String msg) {
    super(msg);
  }

  /** Constructor with message and original cause */
  public SmsSendException(String msg, Throwable cause) {
    super(msg, cause);
  }
}

