package com.bank.behavioral.state;

/** Normal account: everything is allowed. */
public final class ActiveState implements AccountState {

  static final ActiveState INSTANCE = new ActiveState();

  private ActiveState() {}

  @Override
  public String name() {
    return "ACTIVE";
  }

  @Override
  public void checkDeposit(AccountLifecycle lifecycle) {}

  @Override
  public void checkWithdrawal(AccountLifecycle lifecycle) {}

  @Override
  public void freeze(AccountLifecycle lifecycle) {
    lifecycle.changeState(FrozenState.INSTANCE);
  }

  @Override
  public void activate(AccountLifecycle lifecycle) {
    // already active - nothing to do
  }

  @Override
  public void close(AccountLifecycle lifecycle) {
    if (lifecycle.account().getBalance().signum() != 0) {
      throw new IllegalStateException(
          "Cannot close " + lifecycle.account().getAccountNumber()
              + ": balance is " + lifecycle.account().getBalance() + ", must be 0.00");
    }
    lifecycle.changeState(ClosedState.INSTANCE);
  }
}
