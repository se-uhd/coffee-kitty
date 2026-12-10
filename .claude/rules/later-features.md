---
description: "the tables of later features and the rules for money (FR-4 to FR-6, FR-10 to FR-12, FR-15 to FR-19)."
paths:
  - "requirements/**"
  - "domain/src/main/kotlin/de/seuhd/campuscoffee/domain/model/**"
  - "domain/src/main/kotlin/de/seuhd/campuscoffee/domain/ports/data/**"
  - "data/src/main/**"
---

# Tables of later features

The migrations V6 to V12 create the tables of later features, which the coffee app of SE@UHD has. Their columns and
constraints follow that app without its event log. No endpoint and no domain service uses them yet.

- The price per cup, the payments, the beans, and the ratings have a domain model, a data port, an entity mapper, and a
  data adapter. A domain service, DTOs, and a controller are missing, and only the payments have an API port,
  `PaymentService`, whose function `recordDeposit` records a deposit (FR-4 and FR-10).
- `ModelConstraintsTest` checks the constraints of `CoffeePrice`, `Payment`, `CoffeeBean`, and `CoffeeRating`, because
  no domain service checks them yet. The limits of the amount of a payment depend on the kind of payment, so the domain
  service of the operation has to check them (ADR-027).
- The expenses have only a JPA entity and a repository with the queries that a data adapter needs.
- `UserBalanceEntity` and `KittyBalanceEntity` do not extend `Entity`, because their tables have neither a random id
  nor timestamps, so neither `EntityMapper` nor `CrudDataServiceImpl` applies to them. `BalanceDataServiceImpl`
  therefore reads and writes the balances through the repositories.
- `ExpenseEntity.expenseType` is a `String` with the values `BEANS` and `OTHER`, which MapStruct can map to the
  constants of a domain enum with these names.
- No migration stores a price, and every test starts with empty tables, so `CoffeePriceDataService.findCurrent` returns
  null. The startup task and the test setup have to store the start price, as `BootstrapAdminLoader` stores the
  bootstrap admin.

## Money

- Coffee Kitty does not store the price of each past coffee, so it cannot compute a balance from the stored data
  afterwards. Every operation that moves money has to change the balances in the same transaction, such as adding or
  undoing a coffee, a correction, a deposit, and an expense.
- A domain service changes a balance through `BalanceDataService`. No domain service changes a balance yet.
- No migration inserts a balance row, so `BalanceDataServiceImpl` inserts a missing row with `ON CONFLICT DO NOTHING`.
  It then adds the amount with one `UPDATE`, which locks the row until the transaction ends, and never writes a balance
  that it read, because a locking query can return a stale entity from the persistence context (ADR-029).
- A negative amount lowers a balance. The data port refuses a negative kitty balance with a `DataConstraintException`
  (500), so the domain service of an operation that lowers the kitty balance checks the amount first. The check needs
  the kitty balance under the row lock, because two transactions can read the same balance with `getKittyBalanceCents`
  and both pass the check. Such an operation needs a new function of `BalanceDataService` that inserts a missing row and
  reads the kitty balance with `SELECT ... FOR UPDATE` as a number, because a locking query for an entity can return a
  stale entity (ADR-029).
- A transaction locks the balance of a user before the kitty balance, because two transactions that take the two locks
  in a different order can block each other.
- An undo has to raise the balance by the amount by which the coffee lowered it, even when the price per cup changed in
  between (FR-11). The column `coffee_times.price_cents` (V12) holds this amount, and no JPA entity maps it yet. The
  implementation of FR-5 has to store the price with the time of each coffee, for example in an embeddable class with
  the time and the price, and the implementation of FR-11 has to use it.
- Coffee Kitty drops the time and the price of a coffee outside its grace period when the user adds a coffee, so a
  correction cannot use the price of a coffee that it removes. A correction changes the balance by the price per cup at
  the time of the correction for each coffee that it adds or removes (FR-18).
