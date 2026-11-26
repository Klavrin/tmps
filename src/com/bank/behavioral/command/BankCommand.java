package com.bank.behavioral.command;

import com.bank.behavioral.chain.TransactionRequest;

/**
 * <b>Behavioral pattern: Command.</b> A money operation turned into an
 * object: it can be validated before it runs, kept in a history, printed
 * and undone.
 */
public interface BankCommand {

  /** What the validation chain should check before this command runs. */
  TransactionRequest request();

  void execute();

  /** Books the opposite movement. Throws {@link IllegalStateException} if that is impossible. */
  void undo();

  String describe();
}
