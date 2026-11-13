package com.bank.structural.adapter;

import com.bank.account.Account;
import com.bank.service.TransactionService;

import java.math.BigDecimal;

/**
 * The ADAPTER: translates our {@link PaymentGateway} calls into
 * {@link ExternalCardNetwork} calls (BigDecimal -> cents, status string ->
 * boolean) and books the money through the normal {@link TransactionService}.
 *
 * <p>Swapping to another vendor means writing another adapter. Nothing
 * else changes.
 */
public class CardNetworkAdapter implements PaymentGateway {

  private final ExternalCardNetwork network;
  private final TransactionService transactions;

  public CardNetworkAdapter(ExternalCardNetwork network, TransactionService transactions) {
    this.network = network;
    this.transactions = transactions;
  }

  @Override
  public boolean topUp(Account account, String cardReference, BigDecimal amount) {
    long cents = amount.movePointRight(2).longValueExact();
    String result = network.settle(cardReference, cents);
    if (!result.equals("APPROVED")) {
      return false;
    }
    transactions.deposit(account, amount);
    return true;
  }
}
