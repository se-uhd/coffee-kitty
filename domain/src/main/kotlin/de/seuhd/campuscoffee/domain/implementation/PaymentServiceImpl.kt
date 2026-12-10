package de.seuhd.campuscoffee.domain.implementation

import de.seuhd.campuscoffee.domain.exceptions.ValidationException
import de.seuhd.campuscoffee.domain.model.Payment
import de.seuhd.campuscoffee.domain.model.User
import de.seuhd.campuscoffee.domain.model.UserBalance
import de.seuhd.campuscoffee.domain.ports.api.PaymentService
import de.seuhd.campuscoffee.domain.ports.data.BalanceDataService
import de.seuhd.campuscoffee.domain.ports.data.PaymentDataService
import de.seuhd.campuscoffee.domain.ports.data.UserDataService
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.util.UUID

/**
 * The domain implementation of [PaymentService]. [recordDeposit] stores the deposit and raises the balance of the user
 * and the kitty balance in one transaction. If one of these steps fails, the database stores none of them. Coffee Kitty
 * cannot compute a balance from the stored data afterwards, because it does not store the price of each past coffee.
 */
@Service
class PaymentServiceImpl(
    private val paymentDataService: PaymentDataService,
    private val balanceDataService: BalanceDataService,
    private val userDataService: UserDataService,
    private val domainValidator: DomainValidator
) : PaymentService {
    @Transactional
    override fun recordDeposit(
        userId: UUID,
        amountCents: Int,
        note: String?,
        actingUser: User
    ): Payment {
        requireAdmin(actingUser, "record a deposit")
        val user = userDataService.getById(userId)
        // ADR-027 the limits of a deposit
        if (amountCents !in Payment.MIN_DEPOSIT_CENTS..Payment.MAX_DEPOSIT_CENTS) {
            throw ValidationException(Payment.DEPOSIT_AMOUNT_MESSAGE)
        }
        val newDeposit = Payment(user = user, amountCents = amountCents, note = note?.takeUnless { it.isBlank() })
        domainValidator.requireValid(newDeposit)
        val deposit = paymentDataService.upsert(newDeposit)
        balanceDataService.raiseBalance(userId, amountCents)
        balanceDataService.raiseKittyBalance(amountCents)
        return deposit
    }

    override fun getBalance(userId: UUID): UserBalance {
        val user = userDataService.getById(userId)
        return UserBalance(user = user, balanceCents = balanceDataService.getBalanceCents(userId))
    }

    override fun getKittyBalanceCents(): Long = balanceDataService.getKittyBalanceCents()
}
