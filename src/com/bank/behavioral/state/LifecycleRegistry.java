package com.bank.behavioral.state;

import com.bank.account.Account;
import java.util.HashMap;
import java.util.Map;

/** Keeps one {@link AccountLifecycle} per account, created on first use (ACTIVE). */
public class LifecycleRegistry {

  private final Map<String, AccountLifecycle> lifecycles = new HashMap<>();

  public AccountLifecycle of(Account account) {
    return lifecycles.computeIfAbsent(account.getAccountNumber(), n -> new AccountLifecycle(account));
  }
}
