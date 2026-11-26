package com.bank.behavioral.command;

import com.bank.account.WithdrawableAccount;
import com.bank.behavioral.chain.TransactionRequest;
import com.bank.service.TransactionService;
import java.math.BigDecimal;

/** Concrete command: take money out of an account. */
public class WithdrawCommand implements BankCommand {

  private final TransactionService service;
  private final WithdrawableAccount account;
  private final BigDecimal amount;

  public WithdrawCommand(TransactionService service, WithdrawableAccount account, BigDecimal amount) {
    this.service = service;
    this.account = account;
    this.amount = amount;
  }

  @Override
  public TransactionRequest request() {
    return TransactionRequest.withdraw(account, amount);
  }

  @Override
  public void execute() {
    service.withdraw(account, amount);
  }

  @Override
  public void undo() {
    service.deposit(account, amount);
  }

  @Override
  public String describe() {
    return "withdraw " + amount + " <- " + account.getAccountNumber();
  }
}
