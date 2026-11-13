package com.bank.structural.decorator;

import com.bank.notification.TransactionListener;
import com.bank.transaction.Transaction;
import com.bank.transaction.TransactionType;

import java.util.EnumSet;
import java.util.Set;

/** Only passes the chosen transaction types on to the wrapped listener. */
public class TypeFilterListener extends ListenerDecorator {

  private final Set<TransactionType> allowed;

  public TypeFilterListener(TransactionListener inner, TransactionType first, TransactionType... rest) {
    super(inner);
    this.allowed = EnumSet.of(first, rest);
  }

  @Override
  public void onTransaction(Transaction transaction) {
    if (allowed.contains(transaction.type())) {
      super.onTransaction(transaction);
    }
  }
}
