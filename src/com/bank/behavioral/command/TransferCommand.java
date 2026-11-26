package com.bank.behavioral.command;

import com.bank.account.Account;
import com.bank.account.WithdrawableAccount;
import com.bank.behavioral.chain.TransactionRequest;
import com.bank.service.TransactionService;
import java.math.BigDecimal;

/** Concrete command: move money between two accounts. */
public class TransferCommand implements BankCommand {

  private final TransactionService service;
  private final WithdrawableAccount from;
  private final Account to;
  private final BigDecimal amount;

  public TransferCommand(TransactionService service, WithdrawableAccount from, Account to, BigDecimal amount) {
    this.service = service;
    this.from = from;
    this.to = to;
    this.amount = amount;
  }

  @Override
  public TransactionRequest request() {
    return TransactionRequest.transfer(from, to, amount);
  }

  @Override
  public void execute() {
    service.transfer(from, to, amount);
  }

  @Override
  public void undo() {
    if (!(to instanceof WithdrawableAccount back) || !back.canWithdraw(amount)) {
      throw new IllegalStateException("cannot send " + amount + " back from " + to);
    }
    service.transfer(back, from, amount);
  }

  @Override
  public String describe() {
    return "transfer " + amount + "  " + from.getAccountNumber() + " -> " + to.getAccountNumber();
  }
}
