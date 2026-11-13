# Lab 2 — Structural Design Patterns

This lab applies **three structural design patterns** — **Adapter**,
**Decorator** and **Facade** — to the banking domain from labs 0 and 1. Structural
patterns are about *how classes and objects are composed* into larger
structures. The banking rules do not change; what changes is how the parts are
connected.

All new code lives in `src/com/bank/structural/`. Run the walkthrough with:

```bash
./run.sh --structural
```

---

## 1. The domain

Same bank as before. The classes the new patterns touch:

| Entity | Role in lab 2 |
|---|---|
| `Account` / `WithdrawableAccount` | the objects money is booked on |
| `TransactionService` | books deposits, withdrawals and transfers |
| `TransactionListener` | a reaction to each transaction (`ConsoleNotifier`, `LargeTransactionAlert`) |
| `Bank` | record that wires repositories and services together |
| `AccountFactory` / `AccountSpec` | lab 1 creational code, reused by the Facade |
| `StatementPrinter` | prints summaries and statements |

---

## 2. Patterns at a glance

| # | Pattern | Problem it solves | Main classes |
|---|---|---|---|
| 1 | **Adapter** | A third-party card network has an API that does not fit our domain. | `PaymentGateway`, `CardNetworkAdapter`, `ExternalCardNetwork` |
| 2 | **Decorator** | We want to add behaviour to listeners without editing them or exploding the class hierarchy. | `ListenerDecorator`, `TypeFilterListener`, `CountingListener` |
| 3 | **Facade** | One business action touches five or six classes. | `BankingFacade` |

Where each lives:

```
src/com/bank/structural/
├── StructuralDemo.java            ← walkthrough (./run.sh --structural)
├── adapter/
│   ├── PaymentGateway.java        ← Target
│   ├── CardNetworkAdapter.java    ← Adapter
│   └── ExternalCardNetwork.java   ← Adaptee
├── decorator/
│   ├── ListenerDecorator.java     ← abstract Decorator
│   ├── TypeFilterListener.java    ← concrete Decorator
│   └── CountingListener.java      ← concrete Decorator
└── facade/
    └── BankingFacade.java         ← Facade
```

---

## 3. Adapter — `CardNetworkAdapter`

**Files:** `src/com/bank/structural/adapter/`

### Problem

The bank wants to accept card top-ups from an external card network. That
vendor's class (`ExternalCardNetwork`) is code we cannot change, and its API
does not match ours:

| | Our domain | Vendor API |
|---|---|---|
| Amount | `BigDecimal` (`120.50`) | `long` cents (`12050`) |
| Result | `boolean` | `"APPROVED"` / `"DECLINED:LIMIT_EXCEEDED"` |
| Booking | `TransactionService.deposit(...)` | does not exist |

### Solution

Define the interface *we* want (the **Target**) and write an **Adapter** that
implements it by translating calls to the vendor class (the **Adaptee**).

```java
// Target: what the bank code depends on
public interface PaymentGateway {
  boolean topUp(Account account, String cardReference, BigDecimal amount);
}
```

```java
// Adaptee: third-party code, cannot be changed
public class ExternalCardNetwork {
  public String settle(String cardReference, long amountInCents) { ... }
}
```

```java
// Adapter: converts amounts and results, then books the money normally
public class CardNetworkAdapter implements PaymentGateway {

  private final ExternalCardNetwork network;
  private final TransactionService transactions;

  @Override
  public boolean topUp(Account account, String cardReference, BigDecimal amount) {
    long cents = amount.movePointRight(2).longValueExact();   // BigDecimal -> cents
    String result = network.settle(cardReference, cents);
    if (!result.equals("APPROVED")) {                         // String -> boolean
      return false;
    }
    transactions.deposit(account, amount);                    // normal booking path
    return true;
  }
}
```

### Where it is used

`StructuralDemo.adapter()` creates the adapter and uses it only through the
`PaymentGateway` type:

```java
PaymentGateway gateway = new CardNetworkAdapter(new ExternalCardNetwork(), bank.transactionService());
gateway.topUp(alice, "CARD-1", money("120.50"));        // true  -> deposit booked
gateway.topUp(alice, "CARD-1", money("9999999.00"));    // false -> vendor declined, nothing booked
```

The deposit goes through `TransactionService.deposit`, so the existing
listeners (`ConsoleNotifier`, ...) fire exactly as for a cash deposit.

### Class diagram

```mermaid
classDiagram
    direction LR

    class PaymentGateway {
        <<interface>>
        +topUp(Account, String, BigDecimal) boolean
    }
    class CardNetworkAdapter {
        -ExternalCardNetwork network
        -TransactionService transactions
        +topUp(Account, String, BigDecimal) boolean
    }
    class ExternalCardNetwork {
        +settle(String, long) String
    }
    class TransactionService {
        +deposit(Account, BigDecimal)
    }
    class Client["Bank code (StructuralDemo)"]

    Client --> PaymentGateway : uses
    PaymentGateway <|.. CardNetworkAdapter : implements
    CardNetworkAdapter --> ExternalCardNetwork : adapts
    CardNetworkAdapter --> TransactionService : books deposit
```

### Benefit and trade-off

- **Benefit:** the bank depends on `PaymentGateway` only. Changing vendor means
  writing one new adapter; no other class changes (Open/Closed).
- **Trade-off:** one extra class and one extra call per request.

---

## 4. Decorator — `ListenerDecorator`

**Files:** `src/com/bank/structural/decorator/`

### Problem

`TransactionService` notifies `TransactionListener`s. We want extra behaviour
around a listener — *"only react to deposits and withdrawals"*, *"count how
many notices were sent"* — and we want to combine these freely. Subclassing
(`CountingConsoleNotifier`, `FilteredCountingConsoleNotifier`, ...) would need a
new class for every combination, and editing `ConsoleNotifier` would give it
several jobs.

### Solution

A **Decorator** is a `TransactionListener` that *also holds* a
`TransactionListener` and forwards to it, adding behaviour before or after.
Because it has the same interface as what it wraps, decorators can be stacked.

```java
// Abstract decorator: is a listener AND has a listener
public abstract class ListenerDecorator implements TransactionListener {
  protected final TransactionListener inner;

  protected ListenerDecorator(TransactionListener inner) {
    this.inner = Objects.requireNonNull(inner, "inner");
  }

  @Override
  public void onTransaction(Transaction transaction) {
    inner.onTransaction(transaction);          // default: just forward
  }
}
```

```java
// Concrete decorator 1: only lets some transaction types through
public class TypeFilterListener extends ListenerDecorator {
  private final Set<TransactionType> allowed;

  @Override
  public void onTransaction(Transaction transaction) {
    if (allowed.contains(transaction.type())) {
      super.onTransaction(transaction);        // forward only if allowed
    }
  }
}
```

```java
// Concrete decorator 2: numbers every transaction it forwards
public class CountingListener extends ListenerDecorator {
  private int count;

  @Override
  public void onTransaction(Transaction transaction) {
    count++;
    System.out.print(Ansi.dim("  #" + count));
    super.onTransaction(transaction);
  }
}
```

### Where it is used

`StructuralDemo.decorator()` stacks them around the existing `ConsoleNotifier`
and registers the result with the unchanged `TransactionService`:

```java
CountingListener counted = new CountingListener(new ConsoleNotifier());
bank.transactionService().addListener(
    new TypeFilterListener(counted, TransactionType.DEPOSIT, TransactionType.WITHDRAWAL));
```

Resulting call chain: `TypeFilterListener → CountingListener → ConsoleNotifier`.
Output for two deposits, a withdrawal and a transfer:

```
  #1  [notice] ACC-1001 DEPOSIT          300.00  -> balance 300.00
  #2  [notice] ACC-1002 DEPOSIT           50.00  -> balance 50.00
  #3  [notice] ACC-1001 WITHDRAWAL        40.00  -> balance 260.00
  notices printed: 3  (transfers were filtered out)
```

**Order matters:** the filter is on the *outside*, so the counter only numbers
notices that were really printed. Swapping the two would count the filtered
transfers too.

### Class diagram

```mermaid
classDiagram
    direction TB

    class TransactionListener {
        <<interface>>
        +onTransaction(Transaction)
    }
    class ConsoleNotifier {
        +onTransaction(Transaction)
    }
    class LargeTransactionAlert {
        +onTransaction(Transaction)
    }
    class ListenerDecorator {
        <<abstract>>
        #TransactionListener inner
        +onTransaction(Transaction)
    }
    class TypeFilterListener {
        -Set~TransactionType~ allowed
        +onTransaction(Transaction)
    }
    class CountingListener {
        -int count
        +onTransaction(Transaction)
        +count() int
    }
    class TransactionService {
        -List~TransactionListener~ listeners
        +addListener(TransactionListener)
    }

    TransactionListener <|.. ConsoleNotifier
    TransactionListener <|.. LargeTransactionAlert
    TransactionListener <|.. ListenerDecorator
    ListenerDecorator <|-- TypeFilterListener
    ListenerDecorator <|-- CountingListener
    ListenerDecorator o--> TransactionListener : wraps (inner)
    TransactionService o--> TransactionListener : notifies
```

Runtime object chain built in the demo:

```mermaid
flowchart LR
    TS["TransactionService"] --> F["TypeFilterListener<br/>DEPOSIT, WITHDRAWAL"]
    F --> C["CountingListener"]
    C --> N["ConsoleNotifier"]
```

### Benefit and trade-off

- **Benefit:** behaviours are small, separate and combinable at runtime;
  `ConsoleNotifier` and `TransactionService` are untouched (Open/Closed,
  Single Responsibility).
- **Trade-off:** many small objects, and the order of wrapping changes the
  result, so it must be chosen deliberately.

---

## 5. Facade — `BankingFacade`

**Files:** `src/com/bank/structural/facade/BankingFacade.java`

### Problem

Opening an account and moving money needs a client to know and coordinate:
`AccountNumberGenerator`, an `AccountFactory`, `AccountSpec`, `AccountRepository`,
`TransactionService`, `InterestService` and `StatementPrinter`. Every client
would repeat that wiring.

### Solution

A **Facade** exposes a few high-level operations and hides the subsystem.
Clients use plain account numbers and amounts.

```java
public class BankingFacade {

  public Account openSavings(String owner, BigDecimal openingDeposit) {
    Account account = new SavingsAccountFactory().create(new AccountSpec(
        bank.numberGenerator().next(), owner, new FixedRateInterest(3.0),
        new BigDecimal("100.00"), null, null));
    return register(account, openingDeposit);          // save + opening deposit
  }

  public void transfer(String fromNumber, String toNumber, BigDecimal amount) {
    bank.transactionService().transfer(findWithdrawable(fromNumber), find(toNumber), amount);
  }

  public void monthEnd()                 { bank.interestService().applyMonthlyInterest(); }
  public void printStatement(String no)  { printer.printStatement(find(no)); }
  public void printSummary()             { printer.printSummary(bank.accountRepository().findAll()); }
  // deposit(...), withdraw(...), openChecking(...) follow the same shape
}
```

It also hides the lookup and type check (`find`, `findWithdrawable`), turning a
wrong number or a non-withdrawable account into a clear `IllegalArgumentException`.

### Where it is used

`StructuralDemo.facade()` runs a whole scenario through the one object:

```java
BankingFacade bank = new BankingFacade(Bank.create());
Account alice = bank.openSavings("Alice", money("1000"));
Account bob   = bank.openChecking("Bob", money("200"));
bank.transfer(alice.getAccountNumber(), bob.getAccountNumber(), money("250"));
bank.monthEnd();
bank.printSummary();
bank.printStatement(alice.getAccountNumber());
```

The Facade is also used in the Adapter and Decorator sections of the demo to
open accounts and move money, so the three patterns work together.

The Facade **reuses lab 1**: it creates accounts with `SavingsAccountFactory` /
`CheckingAccountFactory` (Factory Method) and numbers them with
`AccountNumberGenerator` (Singleton config).

### Class diagram

```mermaid
classDiagram
    direction LR

    class Client["Client (StructuralDemo)"]
    class BankingFacade {
        +openSavings(String, BigDecimal) Account
        +openChecking(String, BigDecimal) Account
        +deposit(String, BigDecimal)
        +withdraw(String, BigDecimal)
        +transfer(String, String, BigDecimal)
        +monthEnd()
        +printStatement(String)
        +printSummary()
    }
    class Bank {
        <<record>>
    }
    class AccountRepository
    class AccountNumberGenerator
    class TransactionService
    class InterestService
    class StatementPrinter
    class SavingsAccountFactory
    class CheckingAccountFactory

    Client --> BankingFacade : only dependency
    BankingFacade --> Bank
    BankingFacade --> StatementPrinter
    BankingFacade --> SavingsAccountFactory
    BankingFacade --> CheckingAccountFactory
    Bank o--> AccountRepository
    Bank o--> AccountNumberGenerator
    Bank o--> TransactionService
    Bank o--> InterestService
```

### Benefit and trade-off

- **Benefit:** clients are short, readable, and decoupled from the subsystem;
  the subsystem can be reorganised behind the facade.
- **Trade-off:** a facade can grow into a "god class". Here it only delegates and
  holds no business rules; those stay in the accounts and services. The
  subsystem classes remain public, so advanced code can still bypass it.

---

## 6. How the patterns are wired into the project

| Class | Change | Pattern |
|---|---|---|
| `structural/adapter/*` (new) | `PaymentGateway`, `CardNetworkAdapter`, `ExternalCardNetwork` | Adapter |
| `structural/decorator/*` (new) | `ListenerDecorator`, `TypeFilterListener`, `CountingListener` | Decorator |
| `structural/facade/BankingFacade` (new) | high-level API over `Bank` | Facade |
| `structural/StructuralDemo` (new) | scripted demo of all three | — |
| `Main` | new `--structural` entry point | — |
| `run.sh`, `README.md` | mention the new flag / lab | — |

Existing classes (`Account`, `TransactionService`, `ConsoleNotifier`, ...) were
**not modified**: the patterns are layered on top, which is the point of
structural patterns.

Honest note: the patterns are exercised by the `--structural` demo. They are
not yet wired into the interactive `BankCli` menus.

---

## 7. Overall class diagram

```mermaid
classDiagram
    direction TB

    %% Facade
    class BankingFacade
    class Bank {
        <<record>>
    }
    BankingFacade --> Bank

    %% Adapter
    class PaymentGateway {
        <<interface>>
    }
    class CardNetworkAdapter
    class ExternalCardNetwork
    PaymentGateway <|.. CardNetworkAdapter
    CardNetworkAdapter --> ExternalCardNetwork

    %% Decorator
    class TransactionListener {
        <<interface>>
    }
    class ListenerDecorator {
        <<abstract>>
    }
    class TypeFilterListener
    class CountingListener
    class ConsoleNotifier
    TransactionListener <|.. ConsoleNotifier
    TransactionListener <|.. ListenerDecorator
    ListenerDecorator <|-- TypeFilterListener
    ListenerDecorator <|-- CountingListener
    ListenerDecorator o--> TransactionListener

    %% shared core
    class TransactionService
    TransactionService o--> TransactionListener
    CardNetworkAdapter --> TransactionService
    Bank o--> TransactionService
```

---

## 8. How the three patterns differ

All three "wrap" something, but for different reasons:

| Pattern | Wrapper's interface | Wraps | Intent |
|---|---|---|---|
| **Adapter** | the one the client wants (differs from the wrapped one) | one incompatible object | make incompatible APIs work together |
| **Decorator** | **same** as the wrapped object | one object of the same type | add behaviour dynamically |
| **Facade** | new and simpler | many objects (a subsystem) | hide complexity behind one entry point |

---

## 9. The other four structural patterns (not implemented)

**Bridge** — separates an *abstraction* from its *implementation* so both can
vary independently, using composition instead of an inheritance matrix.
*Bank example:* a `Statement` abstraction (`SummaryStatement`, `DetailedStatement`)
holding a `StatementRenderer` implementor (`ConsoleRenderer`, `HtmlRenderer`,
`PdfRenderer`). 2 × 3 combinations from 2 + 3 classes, not 6.

```mermaid
classDiagram
    class Statement {
        <<abstract>>
        #StatementRenderer renderer
        +print(Account)
    }
    class SummaryStatement
    class DetailedStatement
    class StatementRenderer {
        <<interface>>
        +render(String)
    }
    class ConsoleRenderer
    class HtmlRenderer
    Statement <|-- SummaryStatement
    Statement <|-- DetailedStatement
    Statement o--> StatementRenderer
    StatementRenderer <|.. ConsoleRenderer
    StatementRenderer <|.. HtmlRenderer
```

**Composite** — arranges objects in a tree and lets clients treat a single
object and a group the same way.
*Bank example:* a `Portfolio` that contains accounts and other portfolios;
`getBalance()` on a family portfolio sums its children recursively.

```mermaid
classDiagram
    class BalanceHolder {
        <<interface>>
        +getBalance() BigDecimal
    }
    class Account {
        +getBalance() BigDecimal
    }
    class Portfolio {
        -List~BalanceHolder~ children
        +add(BalanceHolder)
        +getBalance() BigDecimal
    }
    BalanceHolder <|.. Account
    BalanceHolder <|.. Portfolio
    Portfolio o--> BalanceHolder : children
```

**Flyweight** — shares immutable (intrinsic) state between many objects to save
memory; per-object (extrinsic) state is passed in or kept outside.
*Bank example:* `InterestPolicy` objects are immutable, so a
`InterestPolicyFactory` can return one shared `FixedRateInterest(3.0)` for
thousands of savings accounts instead of one per account.

```mermaid
classDiagram
    class InterestPolicyFactory {
        -Map cache
        +fixedRate(double) InterestPolicy
    }
    class InterestPolicy {
        <<interface>>
    }
    class FixedRateInterest
    class SavingsAccount
    InterestPolicyFactory --> InterestPolicy : returns shared
    InterestPolicy <|.. FixedRateInterest
    SavingsAccount --> InterestPolicy : shares
```

**Proxy** — a stand-in with the *same interface* that controls access to the
real object: virtual (lazy creation), protection (permissions), caching,
logging or remote.
*Bank example:* an `AuditedTransactionRepository` that logs every `save` and
checks permissions before delegating to the real `TransactionRepository`.
(Structurally close to Decorator; the difference is intent — control access vs.
add behaviour.)

```mermaid
classDiagram
    class TransactionStore {
        <<interface>>
        +save(Transaction)
        +findByAccountNumber(String)
    }
    class TransactionRepository
    class AuditedTransactionProxy {
        -TransactionRepository real
        +save(Transaction)
    }
    TransactionStore <|.. TransactionRepository
    TransactionStore <|.. AuditedTransactionProxy
    AuditedTransactionProxy --> TransactionRepository : delegates
```

---

## 10. Why these three patterns?

- **Adapter** — the bank genuinely needs to integrate with external systems it
  cannot change.
- **Decorator** — listeners are already a plug-in point (lab 0, Open/Closed);
  decorators extend that idea without touching any listener.
- **Facade** — after lab 1 there are many creation and service classes; a facade
  gives clients one door into them.

Bridge, Composite, Flyweight and Proxy were not chosen because the current domain
has no immediate need: there is only one statement format, no account hierarchy
to aggregate, no large volume of identical objects, and no access-control
requirement.

---

## 11. Running it

```bash
# the structural-patterns walkthrough
./run.sh --structural

# earlier labs
./run.sh --creational
./run.sh --demo

# compile by hand
javac -d out $(find src -name "*.java")
java -cp out com.bank.Main --structural
```

---

## 12. Possible extensions

- Make `BankCli` use `BankingFacade` instead of wiring services itself.
- Add an `AuditLogListener` decorator that writes to a file.
- Add a second adapter (e.g. a bank-transfer network) behind the same
  `PaymentGateway`.
- Implement the Proxy example above as a protection proxy around
  `TransactionRepository`.
