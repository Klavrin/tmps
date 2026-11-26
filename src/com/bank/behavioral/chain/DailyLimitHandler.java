package com.bank.behavioral.chain;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

/**
 * Link 4: caps how much may leave one account in a day. The spent amount is
 * only counted after the whole chain approved the request, so a request
 * rejected further down does not eat into the limit.
 */
public class DailyLimitHandler extends TransactionHandler {

  private final BigDecimal dailyLimit;
  private final Map<String, BigDecimal> spentToday = new HashMap<>();

  public DailyLimitHandler(BigDecimal dailyLimit) {
    this.dailyLimit = dailyLimit;
  }

  @Override
  protected void check(TransactionRequest request) {
    if (!request.movesMoneyOut()) {
      return;
    }
    BigDecimal after = spent(request).add(request.amount());
    if (after.compareTo(dailyLimit) > 0) {
      throw reject("daily limit " + dailyLimit + " exceeded on " + request.source().getAccountNumber()
          + " (already sent " + spent(request) + " today)");
    }
  }

  @Override
  protected void afterApproval(TransactionRequest request) {
    if (request.movesMoneyOut()) {
      spentToday.merge(request.source().getAccountNumber(), request.amount(), BigDecimal::add);
    }
  }

  private BigDecimal spent(TransactionRequest request) {
    return spentToday.getOrDefault(request.source().getAccountNumber(), BigDecimal.ZERO);
  }
}
