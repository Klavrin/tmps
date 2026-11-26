package com.bank.behavioral.chain;

import com.bank.account.WithdrawableAccount;

/** Link 3: money can only leave an account that allows withdrawals and has enough funds. */
public class FundsHandler extends TransactionHandler {

  @Override
  protected void check(TransactionRequest request) {
    if (!request.movesMoneyOut()) {
      return;
    }
    if (!(request.source() instanceof WithdrawableAccount from)) {
      throw reject(request.source().getAccountType() + " " + request.source().getAccountNumber()
          + " does not allow withdrawals");
    }
    if (request.source() == request.target()) {
      throw reject("cannot transfer to the same account");
    }
    if (!from.canWithdraw(request.amount())) {
      throw reject("insufficient funds on " + from.getAccountNumber()
          + ": requested " + request.amount() + ", available " + from.getAvailableFunds());
    }
  }
}
