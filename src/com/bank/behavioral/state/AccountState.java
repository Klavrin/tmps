package com.bank.behavioral.state;

/**
 * <b>Behavioral pattern: State.</b> One object per lifecycle status of an
 * account. Each state decides which operations are allowed and which
 * transitions are legal, so {@link AccountLifecycle} contains no
 * {@code if (status == ...)} chains.
 */
public interface AccountState {

  String name();

  /** Throws {@link IllegalStateException} if money may not come in. */
  void checkDeposit(AccountLifecycle lifecycle);

  /** Throws {@link IllegalStateException} if money may not go out. */
  void checkWithdrawal(AccountLifecycle lifecycle);

  void freeze(AccountLifecycle lifecycle);

  void activate(AccountLifecycle lifecycle);

  void close(AccountLifecycle lifecycle);
}
