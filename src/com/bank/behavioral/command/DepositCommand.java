package com.bank.behavioral.command;

import com.bank.account.Account;
import com.bank.account.WithdrawableAccount;
import com.bank.behavioral.chain.TransactionRequest;
import com.bank.service.TransactionService;
import java.math.BigDecimal;

/** Concrete command: put money on an account. */
public class DepositCommand implements BankCommand {

  private final TransactionService service;
  private final Account account;
  private final BigDecimal amount;

  public DepositCommand(TransactionService service, Account account, BigDecimal amount) {
    this.service = service;
    this.account = account;
    this.amount = amount;
  }

  @Override
  public TransactionRequest request() {
    return TransactionRequest.deposit(account, amount);
  }

  @Override
  public void execute() {
    service.deposit(account, amount);
  }

  @Override
  public void undo() {
    if (!(account instanceof WithdrawableAccount w) || !w.canWithdraw(amount)) {
      throw new IllegalStateException("cannot take " + amount + " back from " + account);
    }
    service.withdraw(w, amount);
  }

  @Override
  public String describe() {
    return "deposit  " + amount + " -> " + account.getAccountNumber();
  }
}
