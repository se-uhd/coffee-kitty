package de.seuhd.campuscoffee.domain.implementation

import de.seuhd.campuscoffee.domain.exceptions.ForbiddenException
import de.seuhd.campuscoffee.domain.exceptions.NotFoundException
import de.seuhd.campuscoffee.domain.exceptions.ValidationException
import de.seuhd.campuscoffee.domain.model.Payment
import de.seuhd.campuscoffee.domain.model.User
import de.seuhd.campuscoffee.domain.model.UserBalance
import de.seuhd.campuscoffee.domain.ports.data.BalanceDataService
import de.seuhd.campuscoffee.domain.ports.data.PaymentDataService
import de.seuhd.campuscoffee.domain.ports.data.UserDataService
import de.seuhd.campuscoffee.domain.tests.TestFixtures
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.NullSource
import org.junit.jupiter.params.provider.ValueSource
import org.mockito.kotlin.any
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import java.util.UUID

/**
 * The unit tests for [PaymentServiceImpl] with Mockito mocks of [PaymentDataService], [BalanceDataService], and
 * [UserDataService]. Before each test, [stubPorts] stubs the lookup of the user and the storing of a payment.
 */
class PaymentServiceTest {
    private val paymentDataService: PaymentDataService = mock()
    private val balanceDataService: BalanceDataService = mock()
    private val userDataService: UserDataService = mock()
    private val service =
        PaymentServiceImpl(paymentDataService, balanceDataService, userDataService, domainValidator())

    private val userId: UUID = UUID(0L, 1L)
    private val user = TestFixtures.regularUser().copy(id = userId)
    private val admin = TestFixtures.admin().copy(id = UUID(0L, 2L))

    @BeforeEach
    fun stubPorts() {
        whenever(userDataService.getById(userId)).thenReturn(user)
        whenever(paymentDataService.upsert(any()))
            .thenAnswer { it.arguments[0] as Payment }
    }

    private fun verifyNothingStored() {
        verify(paymentDataService, never()).upsert(any())
        verify(balanceDataService, never()).raiseBalance(any(), any())
        verify(balanceDataService, never()).raiseKittyBalance(any())
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = ["", "  "])
    fun `recordDeposit stores a deposit of the user without a note for a missing or blank note`(note: String?) {
        val deposit = service.recordDeposit(userId, 250, note, admin)

        assertThat(deposit).isEqualTo(Payment(user = user, amountCents = 250, note = null))
        verify(paymentDataService).upsert(deposit)
    }

    @ParameterizedTest
    @ValueSource(ints = [1, 250, 100_000])
    fun `recordDeposit raises the balance of the user by the amount`(cents: Int) {
        service.recordDeposit(userId, cents, "  ", admin)

        verify(balanceDataService).raiseBalance(userId, cents)
    }

    @ParameterizedTest
    @ValueSource(ints = [1, 250, 100_000])
    fun `recordDeposit raises the kitty balance by the amount`(cents: Int) {
        service.recordDeposit(userId, cents, "  ", admin)

        verify(balanceDataService).raiseKittyBalance(cents)
    }

    @Test
    fun `recordDeposit stores a deposit of 1 cent without a note`() {
        val deposit = service.recordDeposit(userId, 1, null, admin)

        assertThat(deposit).isEqualTo(Payment(user = user, amountCents = 1, note = null))
        verify(paymentDataService).upsert(deposit)
    }

    @Test
    fun `recordDeposit stores a deposit of 100000 cents with its note of 500 letters`() {
        val note = "Cash".repeat(125)

        val deposit = service.recordDeposit(userId, 100_000, note, admin)

        assertThat(deposit).isEqualTo(Payment(user = user, amountCents = 100_000, note = note))
        verify(paymentDataService).upsert(deposit)
    }

    @ParameterizedTest
    @ValueSource(ints = [-1, 0, 100_001])
    fun `recordDeposit throws ValidationException for an amount outside the limits`(cents: Int) {
        assertThrows<ValidationException> { service.recordDeposit(userId, cents, null, admin) }
        verifyNothingStored()
    }

    @ParameterizedTest
    @ValueSource(ints = [250, 0])
    fun `recordDeposit throws ForbiddenException for a user who is not an admin`(cents: Int) {
        assertThrows<ForbiddenException> { service.recordDeposit(userId, cents, null, user) }
        verifyNothingStored()
    }

    @Test
    fun `recordDeposit throws NotFoundException for an unknown user`() {
        whenever(userDataService.getById(userId)).thenThrow(NotFoundException(User::class.java, userId))

        assertThrows<NotFoundException> { service.recordDeposit(userId, 250, null, admin) }
        verifyNothingStored()
    }

    @Test
    fun `recordDeposit stores a blank note of 501 characters as null`() {
        val deposit = service.recordDeposit(userId, 250, " ".repeat(501), admin)

        assertThat(deposit.note).isNull()
    }

    @Test
    fun `recordDeposit throws ValidationException for a note of 501 letters`() {
        val tooLongNote = "Cash".repeat(125) + "s"

        assertThrows<ValidationException> { service.recordDeposit(userId, 250, tooLongNote, admin) }
        verifyNothingStored()
    }

    @Test
    fun `recordDeposit throws ValidationException for a note with a NUL character`() {
        assertThrows<ValidationException> { service.recordDeposit(userId, 250, "Cash\u0000", admin) }
        verifyNothingStored()
    }

    @Test
    fun `getBalance returns the balance of the user`() {
        whenever(balanceDataService.getBalanceCents(userId)).thenReturn(1250)

        assertThat(service.getBalance(userId)).isEqualTo(UserBalance(user = user, balanceCents = 1250))
    }

    @Test
    fun `getKittyBalanceCents returns the kitty balance`() {
        whenever(balanceDataService.getKittyBalanceCents()).thenReturn(1250)

        assertThat(service.getKittyBalanceCents()).isEqualTo(1250)
    }
}
