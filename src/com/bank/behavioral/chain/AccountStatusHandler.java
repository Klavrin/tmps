package com.bank.behavioral.chain;

import com.bank.behavioral.state.LifecycleRegistry;

/**
 * Link 2: asks the State pattern whether the accounts involved accept this
 * operation (a frozen account cannot send money, a closed one does nothing).
 */
public class AccountStatusHandler extends TransactionHandler {

  private final LifecycleRegistry lifecycles;

  public AccountStatusHandler(LifecycleRegistry lifecycles) {
    this.lifecycles = lifecycles;
  }

  @Override
  protected void check(TransactionRequest request) {
    try {
      if (request.source() != null) {
        lifecycles.of(request.source()).checkWithdrawal();
      }
      if (request.target() != null) {
        lifecycles.of(request.target()).checkDeposit();
      }
    } catch (IllegalStateException e) {
      throw reject(e.getMessage());
    }
  }
}
