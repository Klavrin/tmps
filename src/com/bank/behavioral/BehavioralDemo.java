package com.bank.behavioral;

import com.bank.Bank;
import com.bank.account.Account;
import com.bank.account.WithdrawableAccount;
import com.bank.behavioral.chain.AccountStatusHandler;
import com.bank.behavioral.chain.AmountHandler;
import com.bank.behavioral.chain.DailyLimitHandler;
import com.bank.behavioral.chain.FundsHandler;
import com.bank.behavioral.chain.TransactionHandler;
import com.bank.behavioral.chain.TransactionRejectedException;
import com.bank.behavioral.chain.TransactionRequest;
import com.bank.behavioral.command.BankCommand;
import com.bank.behavioral.command.CommandInvoker;
import com.bank.behavioral.command.DepositCommand;
import com.bank.behavioral.command.TransferCommand;
import com.bank.behavioral.command.WithdrawCommand;
import com.bank.behavioral.state.AccountLifecycle;
import com.bank.behavioral.state.LifecycleRegistry;
import com.bank.console.Ansi;
import com.bank.notification.ConsoleNotifier;
import com.bank.structural.facade.BankingFacade;
import java.math.BigDecimal;

/** Walkthrough of the three behavioral patterns of lab 3. Run: {@code ./run.sh --behavioral}. */
public final class BehavioralDemo {

  private static final BigDecimal DAILY_LIMIT = money("1000");

  private BehavioralDemo() {}

  public static void run() {
    state();
    chain();
    command();
    System.out.println();
    System.out.println("  " + Ansi.green("✔ Behavioral demo finished."));
  }

  private static void state() {
    section("1. State — account lifecycle ACTIVE → FROZEN → ACTIVE → CLOSED");
    BankingFacade facade = new BankingFacade(Bank.create());
    Account dan = facade.openChecking("Dan", money("0"));
    AccountLifecycle lifecycle = new LifecycleRegistry().of(dan);

    System.out.println("  status: " + status(lifecycle));
    lifecycle.freeze();
    System.out.println("  freeze()   -> " + status(lifecycle));
    attempt("checkWithdrawal() while frozen", lifecycle::checkWithdrawal);
    attempt("checkDeposit()    while frozen", lifecycle::checkDeposit);
    attempt("close()           while frozen", lifecycle::close);
    lifecycle.activate();
    System.out.println("  activate() -> " + status(lifecycle));
    lifecycle.close();
    System.out.println("  close()    -> " + status(lifecycle));
    attempt("activate()        when closed", lifecycle::activate);
  }

  private static void chain() {
    section("2. Chain of Responsibility — Amount → Status → Funds → DailyLimit");
    Bank bank = Bank.create();
    BankingFacade facade = new BankingFacade(bank);
    LifecycleRegistry lifecycles = new LifecycleRegistry();
    TransactionHandler chain = validationChain(lifecycles);

    Account erin = facade.openChecking("Erin", money("2000"));
    Account frank = facade.openSavings("Frank", money("500"));
    lifecycles.of(frank).freeze();

    check(chain, "withdraw -5 from Erin", TransactionRequest.withdraw(erin, money("-5")));
    check(chain, "withdraw 1.005 from Erin", TransactionRequest.withdraw(erin, new BigDecimal("1.005")));
    check(chain, "transfer 50 Frank -> Erin (Frank frozen)", TransactionRequest.transfer(frank, erin, money("50")));
    check(chain, "deposit 50 to Frank (frozen accepts deposits)", TransactionRequest.deposit(frank, money("50")));
    check(chain, "withdraw 5000 from Erin", TransactionRequest.withdraw(erin, money("5000")));
    check(chain, "withdraw 700 from Erin", TransactionRequest.withdraw(erin, money("700")));
    check(chain, "withdraw 400 from Erin (700 already used today)", TransactionRequest.withdraw(erin, money("400")));
    check(chain, "transfer 300 Erin -> Erin", TransactionRequest.transfer(erin, erin, money("300")));
  }

  private static void command() {
    section("3. Command — validated, logged and undoable operations");
    Bank bank = Bank.create();
    bank.transactionService().addListener(new ConsoleNotifier());
    BankingFacade facade = new BankingFacade(bank);
    LifecycleRegistry lifecycles = new LifecycleRegistry();
    CommandInvoker invoker = new CommandInvoker(validationChain(lifecycles));

    WithdrawableAccount grace = (WithdrawableAccount) facade.openChecking("Grace", money("800"));
    WithdrawableAccount heidi = (WithdrawableAccount) facade.openSavings("Heidi", money("300"));

    var service = bank.transactionService();
    run(invoker, new DepositCommand(service, grace, money("200")));
    run(invoker, new TransferCommand(service, grace, heidi, money("150")));
    run(invoker, new WithdrawCommand(service, heidi, money("900"))); // rejected by the chain

    System.out.println("  history (newest first):");
    invoker.history().forEach(c -> System.out.println("    • " + c.describe()));
    printBalances(grace, heidi);

    System.out.println("  " + Ansi.bold("undo") + " last two commands:");
    invoker.undoLast();
    invoker.undoLast();
    printBalances(grace, heidi);
    System.out.println("  nothing left to undo? " + !invoker.undoLast());
  }

  /** The same chain used by the Command invoker. Order matters: cheap checks first. */
  private static TransactionHandler validationChain(LifecycleRegistry lifecycles) {
    return TransactionHandler.link(
        new AmountHandler(),
        new AccountStatusHandler(lifecycles),
        new FundsHandler(),
        new DailyLimitHandler(DAILY_LIMIT));
  }

  private static void check(TransactionHandler chain, String label, TransactionRequest request) {
    try {
      chain.handle(request);
      System.out.println("  " + Ansi.green("✔ approved") + "  " + label);
    } catch (TransactionRejectedException e) {
      System.out.println("  " + Ansi.red("✘ rejected") + "  " + label + Ansi.dim("  " + e.getMessage()));
    }
  }

  private static void run(CommandInvoker invoker, BankCommand command) {
    try {
      invoker.run(command);
      System.out.println("  " + Ansi.green("✔ ran") + "  " + command.describe());
    } catch (TransactionRejectedException e) {
      System.out.println("  " + Ansi.red("✘ rejected") + "  " + command.describe() + Ansi.dim("  " + e.getMessage()));
    }
  }

  private static void attempt(String label, Runnable action) {
    try {
      action.run();
      System.out.println("  " + label + " -> " + Ansi.green("allowed"));
    } catch (IllegalStateException e) {
      System.out.println("  " + label + " -> " + Ansi.red("refused") + Ansi.dim("  " + e.getMessage()));
    }
  }

  private static void printBalances(Account... accounts) {
    for (Account a : accounts) {
      System.out.printf("    %-32s balance %s%n", a, Ansi.bold(a.getBalance().toString()));
    }
  }

  private static String status(AccountLifecycle lifecycle) {
    return Ansi.bold(lifecycle.status());
  }

  private static BigDecimal money(String amount) {
    return new BigDecimal(amount).setScale(2);
  }

  private static void section(String title) {
    System.out.println();
    System.out.println(Ansi.style("1;36", "◆ " + title));
  }
}
