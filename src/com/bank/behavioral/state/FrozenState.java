package com.bank.behavioral.state;

/**
 * Frozen (e.g. suspected fraud): money can still come in, nothing can go
 * out. The account must be re-activated before it can be closed.
 */
public final class FrozenState implements AccountState {

  static final FrozenState INSTANCE = new FrozenState();

  private FrozenState() {}

  @Override
  public String name() {
    return "FROZEN";
  }

  @Override
  public void checkDeposit(AccountLifecycle lifecycle) {}

  @Override
  public void checkWithdrawal(AccountLifecycle lifecycle) {
    throw new IllegalStateException(
        "Account " + lifecycle.account().getAccountNumber() + " is frozen: outgoing money is blocked");
  }

  @Override
  public void freeze(AccountLifecycle lifecycle) {
    // already frozen
  }

  @Override
  public void activate(AccountLifecycle lifecycle) {
    lifecycle.changeState(ActiveState.INSTANCE);
  }

  @Override
  public void close(AccountLifecycle lifecycle) {
    throw new IllegalStateException(
        "Account " + lifecycle.account().getAccountNumber() + " is frozen: activate it before closing");
  }
}
