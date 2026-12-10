Feature: Deposit
  An admin records the cash that a user pays into the kitty as a deposit. A deposit raises the balance of the user
  (FR-4) and the kitty balance (FR-10) by the same amount.

  Scenario: Two deposits raise the balance of a user
    Given the balance of "maxmustermann" is 0.00 €
    When "jane_doe" records a deposit of 10.00 € for "maxmustermann"
    Then the balance of "maxmustermann" is 10.00 €
    When "jane_doe" records a deposit of 2.50 € for "maxmustermann"
    Then the balance of "maxmustermann" is 12.50 €

  Scenario: The deposits of two users raise the kitty balance
    Given the kitty balance is 0.00 €
    When "jane_doe" records a deposit of 10.00 € for "maxmustermann"
    And "jane_doe" records a deposit of 2.50 € for "student2023"
    Then the kitty balance is 12.50 €
