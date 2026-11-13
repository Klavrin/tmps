package com.bank.structural.decorator;

import com.bank.notification.TransactionListener;
import com.bank.transaction.Transaction;

import java.util.Objects;

/**
 * Base DECORATOR: is a {@link TransactionListener} AND wraps one.
 *
 * <p><b>Structural pattern: Decorator.</b> Behaviour is stacked around a
 * listener at runtime, without subclassing and without touching
 * {@code TransactionService}.
 */
public abstract class ListenerDecorator implements TransactionListener {

  protected final TransactionListener inner;

  protected ListenerDecorator(TransactionListener inner) {
    this.inner = Objects.requireNonNull(inner, "inner");
  }

  @Override
  public void onTransaction(Transaction transaction) {
    inner.onTransaction(transaction);
  }
}
