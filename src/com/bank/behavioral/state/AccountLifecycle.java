package com.bank.behavioral.state;

import com.bank.account.Account;
import java.util.Objects;

/**
 * <b>State pattern — Context.</b> Holds an account and its current
 * {@link AccountState}, and forwards every request to that state. The
 * behaviour of {@code freeze()}, {@code close()} or a withdrawal check
 * changes when the state object changes.
 */
public class AccountLifecycle {

  private final Account account;
  private AccountState state = ActiveState.INSTANCE;

  public AccountLifecycle(Account account) {
    this.account = Objects.requireNonNull(account, "account");
  }

  public void freeze() {
    state.freeze(this);
  }

  public void activate() {
    state.activate(this);
  }

  public void close() {
    state.close(this);
  }

  public void checkDeposit() {
    state.checkDeposit(this);
  }

  public void checkWithdrawal() {
    state.checkWithdrawal(this);
  }

  public Account account() {
    return account;
  }

  public String status() {
    return state.name();
  }

  /** Only the state classes switch the state. */
  void changeState(AccountState next) {
    state = next;
  }
}
