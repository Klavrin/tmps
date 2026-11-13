package com.bank.structural.adapter;

/**
 * The ADAPTEE: a third-party card network we cannot change.
 *
 * <p>Its API does not fit our domain: amounts are {@code long} cents instead
 * of {@link java.math.BigDecimal}, and results are status strings.
 */
public class ExternalCardNetwork {

  /** Returns "APPROVED" or "DECLINED:&lt;reason&gt;". */
  public String settle(String cardReference, long amountInCents) {
    if (amountInCents <= 0) {
      return "DECLINED:INVALID_AMOUNT";
    }
    if (amountInCents > 500_000_00L) {
      return "DECLINED:LIMIT_EXCEEDED";
    }
    return "APPROVED";
  }
}
