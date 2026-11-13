package com.bank.structural.facade;

import com.bank.Bank;
import com.bank.account.Account;
import com.bank.account.WithdrawableAccount;
import com.bank.creational.factory.AccountSpec;
import com.bank.creational.factory.CheckingAccountFactory;
import com.bank.creational.factory.SavingsAccountFactory;
import com.bank.interest.FixedRateInterest;
import com.bank.interest.NoInterest;
import com.bank.report.StatementPrinter;

import java.math.BigDecimal;

/**
 * <b>Structural pattern: Facade.</b> One simple entry point over the
 * repositories, number generator, factories, transaction service and printer.
 *
 * <p>A client says "open a savings account for Alice" or "transfer 50 from
 * A to B" using plain account numbers, and never has to know which five
 * classes cooperate to make that happen.
 */
public class BankingFacade {

  private final Bank bank;
  private final StatementPrinter printer;

  public BankingFacade(Bank bank) {
    this.bank = bank;
    this.printer = new StatementPrinter(bank.transactionRepository());
  }

  public Account openSavings(String owner, BigDecimal openingDeposit) {
    Account account = new SavingsAccountFactory().create(new AccountSpec(
        bank.numberGenerator().next(), owner, new FixedRateInterest(3.0),
        new BigDecimal("100.00"), null, null));
    return register(account, openingDeposit);
  }

  public Account openChecking(String owner, BigDecimal openingDeposit) {
    Account account = new CheckingAccountFactory().create(new AccountSpec(
        bank.numberGenerator().next(), owner, new NoInterest(),
        null, new BigDecimal("200.00"), null));
    return register(account, openingDeposit);
  }

  public void deposit(String accountNumber, BigDecimal amount) {
    bank.transactionService().deposit(find(accountNumber), amount);
  }

  public void withdraw(String accountNumber, BigDecimal amount) {
    bank.transactionService().withdraw(findWithdrawable(accountNumber), amount);
  }

  public void transfer(String fromNumber, String toNumber, BigDecimal amount) {
    bank.transactionService().transfer(findWithdrawable(fromNumber), find(toNumber), amount);
  }

  public void monthEnd() {
    bank.interestService().applyMonthlyInterest();
  }

  public void printStatement(String accountNumber) {
    printer.printStatement(find(accountNumber));
  }

  public void printSummary() {
    printer.printSummary(bank.accountRepository().findAll());
  }

  private Account register(Account account, BigDecimal openingDeposit) {
    bank.accountRepository().save(account);
    if (openingDeposit != null && openingDeposit.signum() > 0) {
      bank.transactionService().deposit(account, openingDeposit);
    }
    return account;
  }

  private Account find(String accountNumber) {
    return bank.accountRepository().findByNumber(accountNumber)
        .orElseThrow(() -> new IllegalArgumentException("Unknown account " + accountNumber));
  }

  private WithdrawableAccount findWithdrawable(String accountNumber) {
    if (find(accountNumber) instanceof WithdrawableAccount w) {
      return w;
    }
    throw new IllegalArgumentException("Account " + accountNumber + " does not allow withdrawals");
  }
}
