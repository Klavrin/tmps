package com.bank.structural;

import com.bank.Bank;
import com.bank.account.Account;
import com.bank.console.Ansi;
import com.bank.notification.ConsoleNotifier;
import com.bank.structural.adapter.CardNetworkAdapter;
import com.bank.structural.adapter.ExternalCardNetwork;
import com.bank.structural.adapter.PaymentGateway;
import com.bank.structural.decorator.CountingListener;
import com.bank.structural.decorator.TypeFilterListener;
import com.bank.structural.facade.BankingFacade;
import com.bank.transaction.TransactionType;
import java.math.BigDecimal;

/** Walkthrough of the three structural patterns of lab 2. Run: {@code ./run.sh --structural}. */
public final class StructuralDemo {

  private StructuralDemo() {}

  public static void run() {
    adapter();
    decorator();
    facade();
    System.out.println();
    System.out.println("  " + Ansi.green("✔ Structural demo finished."));
  }

  private static void adapter() {
    section("1. Adapter — vendor card network behind our PaymentGateway");
    Bank bank = Bank.create();
    PaymentGateway gateway = new CardNetworkAdapter(
      new ExternalCardNetwork(),
      bank.transactionService()
    );
    bank.transactionService().addListener(new ConsoleNotifier());

    BankingFacade facade = new BankingFacade(bank);
    Account alice = facade.openChecking("Alice", null);

    System.out.println(
      "  top-up 120.50 -> " + gateway.topUp(alice, "CARD-1", money("120.50"))
    );
    System.out.println(
      "  top-up 9999999.00 -> " +
        gateway.topUp(alice, "CARD-1", money("9999999.00")) +
        Ansi.dim("  (vendor declined, nothing booked)")
    );
  }

  private static void decorator() {
    section("2. Decorator — stacking behaviour around a listener");

    // count how many notifications passed through a system
    Bank bank = Bank.create();

    CountingListener counted = new CountingListener(new ConsoleNotifier());
    bank
      .transactionService()
      .addListener(
        new TypeFilterListener(
          counted,
          TransactionType.DEPOSIT,
          TransactionType.WITHDRAWAL
        )
      );

    BankingFacade facade = new BankingFacade(bank);
    Account a = facade.openChecking("Bob", money("300"));
    Account b = facade.openChecking("Carol", money("50"));
    facade.withdraw(a.getAccountNumber(), money("40"));
    facade.transfer(a.getAccountNumber(), b.getAccountNumber(), money("60"));
    System.out.println(
      "  notices printed: " +
        Ansi.bold(String.valueOf(counted.count())) +
        Ansi.dim("  (transfers were filtered out)")
    );
  }

  private static void facade() {
    section("3. Facade — one simple object over the whole bank");
    BankingFacade bank = new BankingFacade(Bank.create());
    Account alice = bank.openSavings("Alice", money("1000"));
    Account bob = bank.openChecking("Bob", money("200"));

    bank.transfer(
      alice.getAccountNumber(),
      bob.getAccountNumber(),
      money("250")
    );
    bank.monthEnd();
    bank.printSummary();
    bank.printStatement(alice.getAccountNumber());
  }

  private static BigDecimal money(String amount) {
    return new BigDecimal(amount).setScale(2);
  }

  private static void section(String title) {
    System.out.println();
    System.out.println(Ansi.style("1;36", "◆ " + title));
  }
}
