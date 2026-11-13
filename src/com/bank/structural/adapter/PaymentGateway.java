package com.bank.structural.adapter;

import com.bank.account.Account;

import java.math.BigDecimal;

/**
 * The TARGET interface: what our bank code wants to talk to.
 *
 * <p><b>Structural pattern: Adapter.</b> The bank only knows this interface,
 * never the vendor API behind it.
 */
public interface PaymentGateway {

  /** Pulls money from a card into the account. Returns true if it was accepted. */
  boolean topUp(Account account, String cardReference, BigDecimal amount);
}
