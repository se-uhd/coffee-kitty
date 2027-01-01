package de.seuhd.campuscoffee.data.persistence.repositories

import de.seuhd.campuscoffee.data.integration.AbstractDataIntegrationTest
import de.seuhd.campuscoffee.data.persistence.entities.CoffeeBeanEntity
import de.seuhd.campuscoffee.data.persistence.entities.ExpenseEntity
import de.seuhd.campuscoffee.data.persistence.entities.KittyBalanceEntity
import de.seuhd.campuscoffee.data.persistence.entities.UserBalanceEntity
import de.seuhd.campuscoffee.data.persistence.entities.UserEntity
import de.seuhd.campuscoffee.domain.exceptions.DataConstraintException
import de.seuhd.campuscoffee.domain.model.CoffeeBean
import de.seuhd.campuscoffee.domain.model.User
import de.seuhd.campuscoffee.domain.ports.data.CoffeeBeanDataService
import de.seuhd.campuscoffee.domain.ports.data.UserDataService
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.assertj.core.api.SoftAssertions.assertSoftly
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.data.repository.findByIdOrNull
import org.springframework.transaction.support.TransactionTemplate
import java.util.UUID

/**
 * The integration tests of the tables `expenses`, `user_balance`, and `kitty_balance` against PostgreSQL. The tests
 * write and read the rows through the repositories, because the table `expenses` has no data port yet and the data
 * port of the balances cannot write a kitty balance with an id other than 1.
 */
class ExpenseAndBalanceRepositoryIntegrationTest : AbstractDataIntegrationTest() {
    @Autowired
    private lateinit var expenseRepository: ExpenseRepository

    @Autowired
    private lateinit var userBalanceRepository: UserBalanceRepository

    @Autowired
    private lateinit var kittyBalanceRepository: KittyBalanceRepository

    @Autowired
    private lateinit var userRepository: UserRepository

    @Autowired
    private lateinit var coffeeBeanRepository: CoffeeBeanRepository

    @Autowired
    private lateinit var userDataService: UserDataService

    @Autowired
    private lateinit var coffeeBeanDataService: CoffeeBeanDataService

    @Autowired
    private lateinit var transactionTemplate: TransactionTemplate

    private lateinit var buyer: UserEntity

    private lateinit var bean: CoffeeBeanEntity

    @BeforeEach
    fun storeBuyerAndBean() {
        val user =
            userDataService.upsert(
                User(loginName = "bert", emailAddress = "bert@se.de", firstName = "Bert", lastName = "Buyer")
            )
        buyer = requireNotNull(userRepository.findByIdOrNull(requireNotNull(user.id)))
        val storedBean = coffeeBeanDataService.upsert(CoffeeBean(name = "Ethiopia Sidamo"))
        bean = requireNotNull(coffeeBeanRepository.findByIdOrNull(requireNotNull(storedBean.id)))
    }

    private fun beanPurchase(kittyAmountCents: Int = 0): ExpenseEntity =
        ExpenseEntity().apply {
            buyer = this@ExpenseAndBalanceRepositoryIntegrationTest.buyer
            expenseType = ExpenseEntity.BEANS_TYPE
            bean = this@ExpenseAndBalanceRepositoryIntegrationTest.bean
            weightGrams = 500
            amountCents = 1299
            privateAmountCents = 1299 - kittyAmountCents
            this.kittyAmountCents = kittyAmountCents
        }

    private fun otherExpense(note: String? = "Filters"): ExpenseEntity =
        ExpenseEntity().apply {
            buyer = this@ExpenseAndBalanceRepositoryIntegrationTest.buyer
            expenseType = ExpenseEntity.OTHER_TYPE
            amountCents = 350
            privateAmountCents = 350
            kittyAmountCents = 0
            this.note = note
        }

    @Test
    fun `findAllByBuyerIdOrderByCreatedAtDesc returns the expenses of the buyer, newest first`() {
        val savedBeanPurchase =
            expenseRepository.saveAndFlush(beanPurchase(kittyAmountCents = 299).apply { id = randomId() })
        val other = expenseRepository.saveAndFlush(otherExpense().apply { id = randomId() })

        val stored = expenseRepository.findAllByBuyerIdOrderByCreatedAtDesc(requireNotNull(buyer.id))

        assertThat(stored.map { it.id }).containsExactly(other.id, savedBeanPurchase.id)
        val storedBeanPurchase = stored.last()
        assertThat(storedBeanPurchase.buyer?.loginName).isEqualTo("bert")
        assertThat(storedBeanPurchase.expenseType).isEqualTo("BEANS")
        assertThat(storedBeanPurchase.bean?.name).isEqualTo("Ethiopia Sidamo")
        assertThat(storedBeanPurchase.weightGrams).isEqualTo(500)
        assertThat(storedBeanPurchase.amountCents).isEqualTo(1299)
        assertThat(storedBeanPurchase.privateAmountCents).isEqualTo(1000)
        assertThat(storedBeanPurchase.kittyAmountCents).isEqualTo(299)
        assertThat(storedBeanPurchase.note).isNull()
        assertThat(stored.first().note).isEqualTo("Filters")
    }

    private fun assertRefused(vararg expenses: Pair<String, ExpenseEntity>) {
        assertSoftly { softly ->
            for ((val description = first, val expense = second) in expenses) {
                expense.id = randomId()
                softly
                    .assertThatThrownBy { expenseRepository.saveAndFlush(expense) }
                    .`as`(description)
                    .isInstanceOf(DataIntegrityViolationException::class.java)
            }
        }
        assertThat(expenseRepository.count()).isZero()
    }

    @Test
    fun `saving a bean purchase without a bean or without a weight above 0 throws DataIntegrityViolationException`() {
        assertRefused(
            "without a bean" to beanPurchase().apply { bean = null },
            "without a weight" to beanPurchase().apply { weightGrams = null },
            "with a weight of 0" to beanPurchase().apply { weightGrams = 0 }
        )
    }

    @Test
    fun `saving an expense of the type OTHER with a bean or a weight throws DataIntegrityViolationException`() {
        assertRefused(
            "with a bean" to otherExpense().also { it.bean = bean },
            "with a weight" to otherExpense().also { it.weightGrams = 250 }
        )
    }

    @Test
    fun `saving an expense with an amount of 0 or a negative share throws DataIntegrityViolationException`() {
        assertRefused(
            "with an amount of 0" to
                otherExpense().apply {
                    amountCents = 0
                    privateAmountCents = 0
                },
            "with a negative private share" to
                otherExpense().apply {
                    privateAmountCents = -1
                    kittyAmountCents = 351
                },
            "with a negative kitty share" to
                otherExpense().apply {
                    privateAmountCents = 351
                    kittyAmountCents = -1
                }
        )
    }

    @Test
    fun `saving an expense with shares that do not add up to its amount throws DataIntegrityViolationException`() {
        assertRefused(
            "with a kitty share of 1 and a private share of the full amount" to
                beanPurchase().apply { kittyAmountCents = 1 }
        )
    }

    @Test
    fun `saving an expense with an unknown type or an empty note throws DataIntegrityViolationException`() {
        assertRefused(
            "with the type MILK" to otherExpense().apply { expenseType = "MILK" },
            "with an empty note" to otherExpense(note = "")
        )
    }

    @Test
    fun `deleting the buyer of an expense throws DataConstraintException`() {
        expenseRepository.saveAndFlush(otherExpense().apply { id = randomId() })

        assertThatThrownBy { userDataService.delete(requireNotNull(buyer.id)) }
            .isInstanceOf(DataConstraintException::class.java)
        assertThat(expenseRepository.count()).isEqualTo(1)
    }

    @Test
    fun `deleting a purchased bean throws DataConstraintException`() {
        expenseRepository.saveAndFlush(beanPurchase().apply { id = randomId() })

        assertThatThrownBy { coffeeBeanDataService.delete(requireNotNull(bean.id)) }
            .isInstanceOf(DataConstraintException::class.java)
        assertThat(expenseRepository.count()).isEqualTo(1)
    }

    @Test
    fun `deleting a user with a balance throws DataConstraintException`() {
        val userId = requireNotNull(buyer.id)
        userBalanceRepository.saveAndFlush(
            UserBalanceEntity().apply {
                this.userId = userId
                balanceCents = -450
            }
        )

        assertThatThrownBy { userDataService.delete(userId) }
            .isInstanceOf(DataConstraintException::class.java)
        assertThat(userBalanceRepository.findByIdOrNull(userId)?.balanceCents).isEqualTo(-450)
    }

    @Test
    fun `raiseBalance lowers the stored balance of the user by a negative amount`() {
        val userId = requireNotNull(buyer.id)
        userBalanceRepository.saveAndFlush(
            UserBalanceEntity().apply {
                this.userId = userId
                balanceCents = 550
            }
        )

        transactionTemplate.executeWithoutResult { userBalanceRepository.raiseBalance(userId, -100) }

        assertThat(userBalanceRepository.findByIdOrNull(userId)?.balanceCents).isEqualTo(450)
    }

    @Test
    fun `raiseBalance lowers the stored kitty balance by a negative amount`() {
        kittyBalanceRepository.saveAndFlush(KittyBalanceEntity().apply { balanceCents = 2000 })

        transactionTemplate.executeWithoutResult { kittyBalanceRepository.raiseBalance(-500) }

        assertThat(kittyBalanceRepository.findByIdOrNull(KittyBalanceEntity.SINGLETON_ID)?.balanceCents).isEqualTo(1500)
    }

    @Test
    fun `saving a kitty balance below 0 throws DataIntegrityViolationException`() {
        assertThatThrownBy { kittyBalanceRepository.saveAndFlush(KittyBalanceEntity().apply { balanceCents = -1 }) }
            .isInstanceOf(DataIntegrityViolationException::class.java)
        assertThat(kittyBalanceRepository.count()).isZero()
    }

    @Test
    fun `saving a kitty balance with an id other than 1 throws DataIntegrityViolationException`() {
        assertThatThrownBy { kittyBalanceRepository.saveAndFlush(KittyBalanceEntity().apply { id = 2 }) }
            .isInstanceOf(DataIntegrityViolationException::class.java)
        assertThat(kittyBalanceRepository.count()).isZero()
    }

    private companion object {
        /** Returns a new random id. A test assigns it to an [ExpenseEntity], as `upsert` does in a data adapter. */
        fun randomId(): UUID = UUID.randomUUID()
    }
}
