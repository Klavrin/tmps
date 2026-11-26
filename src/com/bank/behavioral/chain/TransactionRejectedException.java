package com.bank.behavioral.chain;

/** Thrown by a handler in the chain to stop a request. */
public class TransactionRejectedException extends RuntimeException {

  private final String handler;

  public TransactionRejectedException(String handler, String reason) {
    super("[" + handler + "] " + reason);
    this.handler = handler;
  }

  public String handler() {
    return handler;
  }
}
