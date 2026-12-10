package de.seuhd.campuscoffee.domain.ports.api

import de.seuhd.campuscoffee.domain.exceptions.ForbiddenException
import de.seuhd.campuscoffee.domain.exceptions.NotFoundException
import de.seuhd.campuscoffee.domain.exceptions.ValidationException
import de.seuhd.campuscoffee.domain.model.Payment
import de.seuhd.campuscoffee.domain.model.User
import de.seuhd.campuscoffee.domain.model.UserBalance
import java.util.UUID

/**
 * The API port for the deposits and the balances. The controllers call it to record a deposit and to read the balance
 * of a user and the kitty balance. `PaymentServiceImpl` in the domain module implements it.
 */
interface PaymentService {
    /**
     * Records a deposit of [amountCents] for the user with [userId] and raises the balance of the user (FR-4) and the
     * kitty balance (FR-10) by the amount, all in one transaction. It checks first that [actingUser] is an admin. The
     * coffee app of SE@UHD has a function with the same name.
     *
     * @param userId      the id of the user who paid the deposit
     * @param amountCents the amount in euro cents, from [Payment.MIN_DEPOSIT_CENTS] to [Payment.MAX_DEPOSIT_CENTS]
     * @param note        the note, or null for a deposit without a note. A blank note is stored as null.
     * @param actingUser  the user who sends the request
     * @return the stored deposit
     * @throws ForbiddenException if [actingUser] is not an admin
     * @throws NotFoundException if no user has [userId]
     * @throws ValidationException if [amountCents] is outside its limits or [note] breaks a constraint of [Payment]
     */
    fun recordDeposit(
        userId: UUID,
        amountCents: Int,
        note: String?,
        actingUser: User
    ): Payment

    /**
     * Returns the balance of the user with [userId] (FR-15).
     *
     * @param userId the id of the user
     * @throws NotFoundException if no user has [userId]
     */
    fun getBalance(userId: UUID): UserBalance

    /** Returns the kitty balance in euro cents (FR-16). */
    fun getKittyBalanceCents(): Long
}
