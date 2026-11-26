package com.bank.behavioral.state;

/** Final state: no money moves and no transition leads out of it. */
public final class ClosedState implements AccountState {

  static final ClosedState INSTANCE = new ClosedState();

  private ClosedState() {}

  @Override
  public String name() {
    return "CLOSED";
  }

  @Override
  public void checkDeposit(AccountLifecycle lifecycle) {
    throw closed(lifecycle);
  }

  @Override
  public void checkWithdrawal(AccountLifecycle lifecycle) {
    throw closed(lifecycle);
  }

  @Override
  public void freeze(AccountLifecycle lifecycle) {
    throw closed(lifecycle);
  }

  @Override
  public void activate(AccountLifecycle lifecycle) {
    throw closed(lifecycle);
  }

  @Override
  public void close(AccountLifecycle lifecycle) {
    // already closed
  }

  private static IllegalStateException closed(AccountLifecycle lifecycle) {
    return new IllegalStateException(
        "Account " + lifecycle.account().getAccountNumber() + " is closed");
  }
}
