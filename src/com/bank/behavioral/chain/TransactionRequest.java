package com.bank.behavioral.chain;

import com.bank.account.Account;
import java.math.BigDecimal;

/**
 * What travels along the chain. {@code source} is the account money leaves
 * (null for a deposit), {@code target} the account money enters (null for a
 * withdrawal).
 */
public record TransactionRequest(Operation operation, Account source, Account target, BigDecimal amount) {

  public static TransactionRequest deposit(Account to, BigDecimal amount) {
    return new TransactionRequest(Operation.DEPOSIT, null, to, amount);
  }

  public static TransactionRequest withdraw(Account from, BigDecimal amount) {
    return new TransactionRequest(Operation.WITHDRAW, from, null, amount);
  }

  public static TransactionRequest transfer(Account from, Account to, BigDecimal amount) {
    return new TransactionRequest(Operation.TRANSFER, from, to, amount);
  }

  public boolean movesMoneyOut() {
    return source != null;
  }
}
