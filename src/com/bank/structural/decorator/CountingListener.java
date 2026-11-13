package com.bank.structural.decorator;

import com.bank.console.Ansi;
import com.bank.notification.TransactionListener;
import com.bank.transaction.Transaction;

/** Counts the transactions that reach the wrapped listener and prints the running number. */
public class CountingListener extends ListenerDecorator {

  private int count;

  public CountingListener(TransactionListener inner) {
    super(inner);
  }

  @Override
  public void onTransaction(Transaction transaction) {
    count++;
    System.out.print(Ansi.dim("  #" + count));
    super.onTransaction(transaction);
  }

  public int count() {
    return count;
  }
}
