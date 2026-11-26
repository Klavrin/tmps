package com.bank.behavioral.chain;

/** Link 1: the amount must be positive and have at most two decimals. */
public class AmountHandler extends TransactionHandler {

  @Override
  protected void check(TransactionRequest request) {
    if (request.amount() == null || request.amount().signum() <= 0) {
      throw reject("amount must be greater than zero, was " + request.amount());
    }
    if (request.amount().stripTrailingZeros().scale() > 2) {
      throw reject("amount " + request.amount() + " has more than two decimals");
    }
  }
}
