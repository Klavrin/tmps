package com.bank.behavioral.chain;

/**
 * <b>Behavioral pattern: Chain of Responsibility.</b> Each handler checks one
 * rule. If the rule fails it rejects the request; otherwise it passes the
 * request to the next handler. The sender only knows the first link.
 *
 * <pre>
 * TransactionHandler chain = TransactionHandler.link(
 *     new AmountHandler(), new AccountStatusHandler(registry),
 *     new FundsHandler(), new DailyLimitHandler(limit));
 * chain.handle(request);
 * </pre>
 */
public abstract class TransactionHandler {

  private TransactionHandler next;

  /** Connects handlers in the given order and returns the first one. */
  public static TransactionHandler link(TransactionHandler first, TransactionHandler... rest) {
    TransactionHandler current = first;
    for (TransactionHandler handler : rest) {
      current.next = handler;
      current = handler;
    }
    return first;
  }

  /** Checks this handler's rule, then hands the request on. */
  public final void handle(TransactionRequest request) {
    check(request);
    if (next != null) {
      next.handle(request);
    }
    afterApproval(request);  // only reached if no later link rejected the request
  }

  /** The rule of this link. Throw {@link TransactionRejectedException} to stop the chain. */
  protected abstract void check(TransactionRequest request);

  /** Called on the way back, only when every handler accepted the request. */
  protected void afterApproval(TransactionRequest request) {}

  protected TransactionRejectedException reject(String reason) {
    return new TransactionRejectedException(getClass().getSimpleName(), reason);
  }
}
