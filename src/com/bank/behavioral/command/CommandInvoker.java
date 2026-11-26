package com.bank.behavioral.command;

import com.bank.behavioral.chain.TransactionHandler;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

/**
 * <b>Command pattern — Invoker.</b> Runs commands without knowing what they
 * do. Before running one it sends the command's request through the
 * validation chain; after a successful run it keeps the command so it can be
 * undone later (last in, first out).
 */
public class CommandInvoker {

  private final TransactionHandler validation;
  private final Deque<BankCommand> history = new ArrayDeque<>();

  public CommandInvoker(TransactionHandler validation) {
    this.validation = validation;
  }

  /** Validates, executes and remembers the command. Rejections propagate to the caller. */
  public void run(BankCommand command) {
    validation.handle(command.request());
    command.execute();
    history.push(command);
  }

  /** Undoes the most recent command. Returns false when there is nothing to undo. */
  public boolean undoLast() {
    if (history.isEmpty()) {
      return false;
    }
    BankCommand last = history.peek();
    last.undo();          // if undo throws, the command stays in the history
    history.pop();
    return true;
  }

  /** Most recent first. */
  public List<BankCommand> history() {
    return List.copyOf(history);
  }
}
