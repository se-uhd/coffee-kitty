package de.seuhd.campuscoffee.domain.model

/**
 * The domain model of the balance of a [user] in euro cents ([balanceCents]). The balance is negative when the user
 * owes the kitty money and positive when the kitty owes the user money. It is 0 for a user without a deposit. The class
 * does not implement [DomainModel], because a balance has no id of its own.
 */
data class UserBalance(
    val user: User,
    val balanceCents: Long
)
