# Lab 3 — Behavioral Design Patterns

This lab applies **three behavioral design patterns** — **State**,
**Chain of Responsibility** and **Command** — to the banking domain from labs
0–2. Behavioral patterns are about *how objects share responsibilities and talk
to each other*: who decides, who validates, who runs an operation and how it is
undone.

All new code lives in `src/com/bank/behavioral/`. Run the walkthrough with:

```bash
./run.sh --behavioral
```

---

## 1. The domain

Same bank as before. The classes the new patterns touch:

| Entity | Role in lab 3 |
|---|---|
| `Account` / `WithdrawableAccount` | the objects money is booked on |
| `TransactionService` | books deposits, withdrawals and transfers (the command *receiver*) |
| `Bank` | record that wires repositories and services together |
| `BankingFacade` | lab 2 Facade, used by the demo to open accounts |
| `ConsoleNotifier` | lab 0 listener, prints every booked transaction |

Two behavioral patterns were already in the project from lab 0 and are **not**
counted here: `InterestPolicy` is a **Strategy**, and `TransactionListener` is
an **Observer**. Lab 3 adds three new ones.

---

## 2. Patterns at a glance

| # | Pattern | Problem it solves | Main classes |
|---|---|---|---|
| 1 | **State** | What an account may do depends on its status (active, frozen, closed). | `AccountState`, `ActiveState`, `FrozenState`, `ClosedState`, `AccountLifecycle` |
| 2 | **Chain of Responsibility** | A transaction must pass several independent checks before it runs. | `TransactionHandler`, `AmountHandler`, `AccountStatusHandler`, `FundsHandler`, `DailyLimitHandler` |
| 3 | **Command** | Operations should be validated, kept in a history and undone. | `BankCommand`, `DepositCommand`, `WithdrawCommand`, `TransferCommand`, `CommandInvoker` |

Where each lives:

```
src/com/bank/behavioral/
├── BehavioralDemo.java              ← walkthrough (./run.sh --behavioral)
├── state/
│   ├── AccountState.java            ← State interface
│   ├── ActiveState.java             ← concrete State
│   ├── FrozenState.java             ← concrete State
│   ├── ClosedState.java             ← concrete State
│   ├── AccountLifecycle.java        ← Context
│   └── LifecycleRegistry.java       ← one lifecycle per account
├── chain/
│   ├── TransactionHandler.java      ← abstract Handler
│   ├── AmountHandler.java           ← concrete Handler
│   ├── AccountStatusHandler.java    ← concrete Handler (asks the State)
│   ├── FundsHandler.java            ← concrete Handler
│   ├── DailyLimitHandler.java       ← concrete Handler
│   ├── TransactionRequest.java      ← the request passed along
│   ├── Operation.java
│   └── TransactionRejectedException.java
└── command/
    ├── BankCommand.java             ← Command interface
    ├── DepositCommand.java          ← concrete Command
    ├── WithdrawCommand.java         ← concrete Command
    ├── TransferCommand.java         ← concrete Command
    └── CommandInvoker.java          ← Invoker (validates, runs, undoes)
```

---

## 3. State — `AccountLifecycle`

**Files:** `src/com/bank/behavioral/state/`

### Problem

A real bank account has a status. A **frozen** account (suspected fraud) still
receives money but cannot send any; a **closed** account does nothing at all;
an account can only be closed when its balance is zero and it is not frozen.

Written with flags, every operation becomes a `switch` over the status, and
every new status means editing all of them:

```java
// what we want to avoid
if (status == FROZEN) throw ...;
else if (status == CLOSED) throw ...;
```

### Solution

Each status is a class implementing `AccountState`. The **Context**
(`AccountLifecycle`) keeps a reference to the current state and forwards every
request to it. The states themselves decide the next state.

```java
public interface AccountState {
  String name();
  void checkDeposit(AccountLifecycle lifecycle);
  void checkWithdrawal(AccountLifecycle lifecycle);
  void freeze(AccountLifecycle lifecycle);
  void activate(AccountLifecycle lifecycle);
  void close(AccountLifecycle lifecycle);
}
```

```java
public class AccountLifecycle {
  private AccountState state = ActiveState.INSTANCE;

  public void freeze()          { state.freeze(this); }
  public void checkWithdrawal() { state.checkWithdrawal(this); }
  // ...
  void changeState(AccountState next) { state = next; }   // only states call this
}
```

```java
public final class FrozenState implements AccountState {
  public void checkWithdrawal(AccountLifecycle l) {
    throw new IllegalStateException("Account ... is frozen: outgoing money is blocked");
  }
  public void activate(AccountLifecycle l) { l.changeState(ActiveState.INSTANCE); }
  // ...
}
```

States hold no data, so each one is a single shared instance.

Transitions:

```mermaid
stateDiagram-v2
    [*] --> ACTIVE
    ACTIVE --> FROZEN : freeze()
    FROZEN --> ACTIVE : activate()
    ACTIVE --> CLOSED : close() [balance = 0]
    CLOSED --> [*]
```

| | deposit | withdraw | freeze | activate | close |
|---|---|---|---|---|---|
| **ACTIVE** | ✔ | ✔ | → FROZEN | – | → CLOSED if balance is 0 |
| **FROZEN** | ✔ | ✘ | – | → ACTIVE | ✘ |
| **CLOSED** | ✘ | ✘ | ✘ | ✘ | – |

### Where it is used

`BehavioralDemo.state()` walks one account through the whole lifecycle, and
`AccountStatusHandler` (the Chain, below) asks the state before any money moves.

### Class diagram

```mermaid
classDiagram
    direction LR
    class AccountLifecycle {
        -Account account
        -AccountState state
        +freeze()
        +activate()
        +close()
        +checkDeposit()
        +checkWithdrawal()
        +status() String
        ~changeState(AccountState)
    }
    class AccountState {
        <<interface>>
        +name() String
        +checkDeposit(AccountLifecycle)
        +checkWithdrawal(AccountLifecycle)
        +freeze(AccountLifecycle)
        +activate(AccountLifecycle)
        +close(AccountLifecycle)
    }
    AccountLifecycle o--> AccountState : current
    AccountState <|.. ActiveState
    AccountState <|.. FrozenState
    AccountState <|.. ClosedState
```

### Benefit and trade-off

- **Benefit:** the rules of each status are in one class; adding a status
  (e.g. `DormantState`) means one new class, no `switch` to edit
  (Open/Closed, Single Responsibility).
- **Trade-off:** more classes than a simple enum; overkill if there were only
  two statuses that rarely change.

---

## 4. Chain of Responsibility — `TransactionHandler`

**Files:** `src/com/bank/behavioral/chain/`

### Problem

Before money moves, several rules must hold: the amount is valid, the accounts'
status allows it, there are enough funds, and the daily outgoing limit is not
exceeded. Putting all of that in one method makes a long, fragile `if` block,
and the order or the set of rules cannot be changed without editing it.

### Solution

Each rule becomes a **handler**. Handlers are linked in a chain; each one
checks its rule and either **rejects** the request (throws
`TransactionRejectedException`) or passes it to the next one. The sender only
knows the first handler.

```java
public abstract class TransactionHandler {
  private TransactionHandler next;

  public static TransactionHandler link(TransactionHandler first, TransactionHandler... rest) { ... }

  public final void handle(TransactionRequest request) {
    check(request);                       // this link's rule
    if (next != null) next.handle(request);
    afterApproval(request);               // reached only if no later link rejected
  }

  protected abstract void check(TransactionRequest request);
  protected void afterApproval(TransactionRequest request) {}
}
```

The concrete handlers, in the order they are linked:

| # | Handler | Rejects when |
|---|---|---|
| 1 | `AmountHandler` | amount ≤ 0 or more than two decimals |
| 2 | `AccountStatusHandler` | the source account's **State** forbids sending, or the target's forbids receiving |
| 3 | `FundsHandler` | source cannot withdraw (fixed deposit), same account, or not enough funds |
| 4 | `DailyLimitHandler` | outgoing total for the day would exceed the limit |

```java
TransactionHandler chain = TransactionHandler.link(
    new AmountHandler(),
    new AccountStatusHandler(lifecycles),
    new FundsHandler(),
    new DailyLimitHandler(money("1000")));

chain.handle(TransactionRequest.withdraw(erin, money("400")));
// -> [DailyLimitHandler] daily limit 1000.00 exceeded on ACC-1001 (already sent 700.00 today)
```

`DailyLimitHandler` only counts the amount in `afterApproval`, so a request that
a later handler rejects does not use up the limit.

### Where it is used

`BehavioralDemo.chain()` sends eight requests through the chain and prints
which handler stopped each one. The same chain is given to the
`CommandInvoker` (below), so every command is validated before it runs.

### Class diagram

```mermaid
classDiagram
    direction LR
    class TransactionHandler {
        <<abstract>>
        -TransactionHandler next
        +link(first, rest...)$ TransactionHandler
        +handle(TransactionRequest)
        #check(TransactionRequest)*
        #afterApproval(TransactionRequest)
    }
    class TransactionRequest {
        <<record>>
        +Operation operation
        +Account source
        +Account target
        +BigDecimal amount
    }
    TransactionHandler --> TransactionHandler : next
    TransactionHandler <|-- AmountHandler
    TransactionHandler <|-- AccountStatusHandler
    TransactionHandler <|-- FundsHandler
    TransactionHandler <|-- DailyLimitHandler
    AccountStatusHandler --> LifecycleRegistry : asks the State
    TransactionHandler ..> TransactionRequest : handles
```

### Benefit and trade-off

- **Benefit:** each rule is small and testable on its own; rules are added,
  removed or reordered where the chain is built, without touching the others
  (Single Responsibility, Open/Closed).
- **Trade-off:** the order matters and is not visible inside any single
  handler; a missing link silently lets requests through.

---

## 5. Command — `BankCommand` and `CommandInvoker`

**Files:** `src/com/bank/behavioral/command/`

### Problem

Calling `transactionService.withdraw(...)` directly runs the operation
immediately and forgets it. The bank also wants to validate every operation
the same way, keep a history of what was done, and **undo** a mistake (book a
reversal).

### Solution

Each operation becomes an object implementing `BankCommand`. It knows its
**receiver** (`TransactionService`) and its parameters, can describe itself and
can book the opposite movement. The **invoker** runs commands without knowing
which kind they are.

```java
public interface BankCommand {
  TransactionRequest request();   // what the chain should validate
  void execute();
  void undo();
  String describe();
}
```

```java
public class TransferCommand implements BankCommand {
  public void execute() { service.transfer(from, to, amount); }
  public void undo()    { service.transfer((WithdrawableAccount) to, from, amount); } // reversal
}
```

```java
public class CommandInvoker {
  private final TransactionHandler validation;
  private final Deque<BankCommand> history = new ArrayDeque<>();

  public void run(BankCommand command) {
    validation.handle(command.request());   // Chain of Responsibility
    command.execute();
    history.push(command);
  }

  public boolean undoLast() { ... }          // LIFO
}
```

| Command | `execute()` | `undo()` (reversal) |
|---|---|---|
| `DepositCommand` | deposit | withdraw the same amount (if the account allows it) |
| `WithdrawCommand` | withdraw | deposit the same amount |
| `TransferCommand` | transfer A → B | transfer B → A (if B allows withdrawals) |

Undo books a **new** compensating transaction instead of deleting history —
the same way a real bank reverses a payment. If a reversal is impossible
(e.g. the money was already spent), `undo()` throws and the command stays in the
history.

### Where it is used

`BehavioralDemo.command()` runs a deposit and a transfer, has a withdrawal
rejected by the chain (so it never enters the history), prints the history,
then undoes the last two commands and shows the balances back where they
started.

### Class diagram

```mermaid
classDiagram
    direction LR
    class BankCommand {
        <<interface>>
        +request() TransactionRequest
        +execute()
        +undo()
        +describe() String
    }
    class CommandInvoker {
        -TransactionHandler validation
        -Deque~BankCommand~ history
        +run(BankCommand)
        +undoLast() boolean
        +history() List~BankCommand~
    }
    class TransactionService {
        +deposit(Account, BigDecimal)
        +withdraw(WithdrawableAccount, BigDecimal)
        +transfer(WithdrawableAccount, Account, BigDecimal)
    }
    CommandInvoker o--> BankCommand : history
    CommandInvoker --> TransactionHandler : validates with
    BankCommand <|.. DepositCommand
    BankCommand <|.. WithdrawCommand
    BankCommand <|.. TransferCommand
    DepositCommand --> TransactionService : receiver
    WithdrawCommand --> TransactionService : receiver
    TransferCommand --> TransactionService : receiver
```

### Benefit and trade-off

- **Benefit:** the invoker treats all operations alike, so validation, logging
  and undo are written once. New operations (e.g. a scheduled payment) are new
  command classes (Open/Closed).
- **Trade-off:** one class per operation; undo must be designed carefully
  because money may have moved on since.

---

## 6. How the three patterns work together

```mermaid
sequenceDiagram
    participant Client as BehavioralDemo
    participant Inv as CommandInvoker
    participant Chain as TransactionHandler chain
    participant State as AccountLifecycle (State)
    participant Cmd as TransferCommand
    participant Svc as TransactionService

    Client->>Inv: run(new TransferCommand(...))
    Inv->>Cmd: request()
    Inv->>Chain: handle(request)
    Chain->>Chain: AmountHandler
    Chain->>State: AccountStatusHandler → checkWithdrawal()
    Chain->>Chain: FundsHandler, DailyLimitHandler
    Chain-->>Inv: approved (or TransactionRejectedException)
    Inv->>Cmd: execute()
    Cmd->>Svc: transfer(from, to, amount)
    Inv->>Inv: history.push(command)
```

- The **Command** decides *what* to do and how to undo it.
- The **Chain** decides *whether* it may be done.
- The **State** decides what each account's status allows, and the chain asks it.

None of the existing classes (`Account`, `TransactionService`, listeners) had to
change; the only edits outside `behavioral/` are the `--behavioral` flag in
`Main` and the docs.

---

## 7. Demo output (abridged)

```
◆ 1. State — account lifecycle ACTIVE → FROZEN → ACTIVE → CLOSED
  freeze()   -> FROZEN
  checkWithdrawal() while frozen -> refused  Account ACC-1001 is frozen: outgoing money is blocked
  close()           while frozen -> refused  Account ACC-1001 is frozen: activate it before closing
  activate() -> ACTIVE
  close()    -> CLOSED

◆ 2. Chain of Responsibility — Amount → Status → Funds → DailyLimit
  ✘ rejected  withdraw -5 from Erin  [AmountHandler] amount must be greater than zero, was -5.00
  ✘ rejected  transfer 50 Frank -> Erin (Frank frozen)  [AccountStatusHandler] ...
  ✘ rejected  withdraw 5000 from Erin  [FundsHandler] insufficient funds ...
  ✔ approved  withdraw 700 from Erin
  ✘ rejected  withdraw 400 from Erin (700 already used today)  [DailyLimitHandler] ...

◆ 3. Command — validated, logged and undoable operations
  ✔ ran  deposit  200.00 -> ACC-1001
  ✔ ran  transfer 150.00  ACC-1001 -> ACC-1002
  ✘ rejected  withdraw 900.00 <- ACC-1002  [FundsHandler] insufficient funds ...
  undo last two commands:
    Checking ACC-1001 (Grace)        balance 800.00
    Savings ACC-1002 (Heidi)         balance 300.00
```

---

## 8. Why these three patterns?

- **State** — account status is a real banking concept whose rules change
  per status.
- **Chain of Responsibility** — transaction validation is naturally a list of
  independent rules applied in order.
- **Command** — undo and an operation history need operations to be objects.

The other behavioral patterns, briefly:

| Pattern | Status in this project |
|---|---|
| Strategy | already present: `InterestPolicy` (`FixedRateInterest`, `TieredInterest`, `NoInterest`) |
| Observer | already present: `TransactionListener` notified by `TransactionService` |
| Template Method | could shape `StatementPrinter` (fixed header/rows/footer, varying format) |
| Memento | could snapshot balances before a month-end run and restore them |
| Iterator | Java's `Iterable` already covers account/transaction traversal |
| Mediator | could coordinate CLI widgets in `BankCli` |
| Visitor | could compute reports over the different account types |
| Interpreter | could parse simple commands like `transfer 50 from A to B` |

---

## 9. Running it

```bash
# the behavioral-patterns walkthrough
./run.sh --behavioral

# earlier labs
./run.sh --structural
./run.sh --creational
./run.sh --demo

# compile by hand
javac -d out $(find src -name "*.java")
java -cp out com.bank.Main --behavioral
```

---

## 10. Possible extensions

- Route `BankingFacade` and `BankCli` operations through `CommandInvoker`, so
  the interactive app gets validation and an "Undo last" menu entry.
- Add a `DormantState` (no activity for 12 months) without editing the
  existing states.
- Add a `LargeAmountApprovalHandler` that requires manager approval above a
  threshold.
- Make undo also give back the daily-limit allowance in `DailyLimitHandler`.
